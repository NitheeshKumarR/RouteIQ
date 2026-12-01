package com.logistics.routeiq;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.dispatch.service.GeoUtils;
import com.logistics.routeiq.service.GoogleOAuthService;
import jakarta.servlet.Filter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class RouteIqEndToEndIntegrationTests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	@Qualifier("springSecurityFilterChain")
	private Filter springSecurityFilterChain;

	@Autowired
	private GoogleOAuthService googleOAuthService;

	private MockMvc mockMvc;

	@BeforeEach
	void setup() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context)
				.addFilters(springSecurityFilterChain)
				.build();
	}

	@Test
	void geoUtilsClusteringAnd2OptWork() {
		List<GeoUtils.GeoPoint> pts = List.of(
				new GeoUtils.GeoPoint(1L, 13.0827, 80.2757),
				new GeoUtils.GeoPoint(2L, 13.0850, 80.2800),
				new GeoUtils.GeoPoint(3L, 12.9719, 80.2437)
		);
		var clusters = GeoUtils.dbscan(pts, 3.0, 1);
		assertEquals(2, clusters.size());

		var opt = GeoUtils.optimizeNearestNeighborAnd2Opt(13.0800, 80.2700, pts);
		assertEquals(3, opt.size());
		double optDist = GeoUtils.totalRouteDistanceKm(13.0800, 80.2700, opt);
		assertTrue(optDist > 0);
	}

	@Test
	void googleOAuthEnforcesVerifiedEmailAndCustomerDefaultRole() {
		assertThrows(IllegalArgumentException.class, () ->
				googleOAuthService.resolveOrCreateUser(
						new GoogleOAuthService.GoogleProfile("sub-unv", "unverified@example.com", false, "Unverified")));

		var created = googleOAuthService.resolveOrCreateUser(
				new GoogleOAuthService.GoogleProfile("sub-123", "google.cust@example.com", true, "Google Customer"));
		assertEquals("CUSTOMER", created.role());
		assertNotNull(created.token());

		// Second sign-in returns same user without duplicate
		var repeat = googleOAuthService.resolveOrCreateUser(
				new GoogleOAuthService.GoogleProfile("sub-123", "google.cust@example.com", true, "Google Customer"));
		assertEquals(created.id(), repeat.id());
	}

	@Test
	void fullFourMemberEndToEndWorkflow() throws Exception {
		// 1. Public signup cannot create ADMIN
		mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"badadmin","email":"bad@example.com","password":"Password123","displayName":"Bad","role":"ADMIN"}
								"""))
				.andExpect(status().isBadRequest());

		// 2. Customer A & Customer B signup + login
		mockMvc.perform(post("/api/auth/signup/customer")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"custA","email":"custa@example.com","password":"Password123","displayName":"Customer A"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("CUSTOMER"));

		mockMvc.perform(post("/api/auth/signup/customer")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"custB","email":"custb@example.com","password":"Password123","displayName":"Customer B"}
								"""))
				.andExpect(status().isCreated());

		String custAToken = loginAndGetToken("custA", "Password123", "USER");
		String custBToken = loginAndGetToken("custB", "Password123", "USER");
		String adminToken = loginAndGetToken(AdminAccount.USERNAME, AdminAccount.getPassword(), "ADMIN");

		// 3. Driver 1 & Driver 2 signup (pending approval)
		String futureExpiry = LocalDate.now().plusYears(2).toString();
		MvcResult drv1Res = mockMvc.perform(post("/api/auth/signup/driver")
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"username":"driver1","email":"drv1@example.com","password":"Password123","displayName":"Driver One",
								"licenseNumber":"TN01-2026-001","licenseExpiryDate":"%s","phoneNumber":"+919876543210","address":"Chennai"}
								""", futureExpiry)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.accountStatus").value("PENDING_APPROVAL"))
				.andExpect(jsonPath("$.driverApprovalStatus").value("PENDING"))
				.andReturn();
		String drv1Token = loginAndGetToken("driver1", "Password123", "DRIVER");

		// Pending driver blocked from protected driver operations
		mockMvc.perform(get("/api/driver-operations/dashboard")
						.header("Authorization", "Bearer " + drv1Token))
				.andExpect(status().isForbidden());

		// Driver 2 signup
		mockMvc.perform(post("/api/auth/signup/driver")
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"username":"driver2","email":"drv2@example.com","password":"Password123","displayName":"Driver Two",
								"licenseNumber":"TN01-2026-002","licenseExpiryDate":"%s","phoneNumber":"+919876543211","address":"Chennai"}
								""", futureExpiry)))
				.andExpect(status().isCreated());
		String drv2Token = loginAndGetToken("driver2", "Password123", "DRIVER");

		// 4. Admin approves both drivers
		String pendingJson = mockMvc.perform(get("/api/drivers/pending")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))))
				.andReturn().getResponse().getContentAsString();

		Long drv1Id = extractIdForField(pendingJson, "username", "driver1");
		Long drv2Id = extractIdForField(pendingJson, "username", "driver2");

		mockMvc.perform(post("/api/drivers/" + drv1Id + "/approve")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

		mockMvc.perform(post("/api/drivers/" + drv2Id + "/approve")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

		// Approved driver can now access driver dashboard
		mockMvc.perform(get("/api/driver-operations/dashboard")
						.header("Authorization", "Bearer " + drv1Token))
				.andExpect(status().isOk());

		// 5. Admin registers two vehicles
		Long veh1Id = extractLongField(mockMvc.perform(post("/api/vehicles")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"registrationNumber":"TN-01-AA-1111","vehicleType":"VAN","brand":"Tata","model":"Ace",
								"manufacturingYear":2024,"maxLoadCapacityKg":500.0}
								"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "id");

		Long veh2Id = extractLongField(mockMvc.perform(post("/api/vehicles")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"registrationNumber":"TN-01-BB-2222","vehicleType":"VAN","brand":"Mahindra","model":"Supro",
								"manufacturingYear":2025,"maxLoadCapacityKg":600.0}
								"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "id");

		// 6. Customer A creates 2 geocoded parcels + invalid weight rejected
		String deadline = LocalDateTime.now().plusDays(2).withNano(0).toString();
		mockMvc.perform(post("/api/parcels")
						.header("Authorization", "Bearer " + custAToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"recipientName":"R1","recipientPhone":"+919999900001","description":"Box 1",
								"weightKg":0,"deliveryDeadline":"%s",
								"deliveryAddress":{"addressLine1":"10 Anna Salai","city":"Chennai","postalCode":"600002","country":"India"}}
								""", deadline)))
				.andExpect(status().isBadRequest());

		String p1Json = mockMvc.perform(post("/api/parcels")
						.header("Authorization", "Bearer " + custAToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"recipientName":"Recip One","recipientPhone":"+919999900001","description":"Laptop",
								"weightKg":10.0,"deliveryDeadline":"%s",
								"deliveryAddress":{"addressLine1":"10 Anna Salai","city":"Chennai","state":"TN","postalCode":"600002","country":"India","latitude":13.0604,"longitude":80.2496}}
								""", deadline)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.trackingNumber", startsWith("RIQ-")))
				.andReturn().getResponse().getContentAsString();
		Long p1Id = extractLongField(p1Json, "id");
		String p1Tracking = extractStringField(p1Json, "trackingNumber");

		String p2Json = mockMvc.perform(post("/api/parcels")
						.header("Authorization", "Bearer " + custAToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"recipientName":"Recip Two","recipientPhone":"+919999900002","description":"Monitor",
								"weightKg":15.0,"deliveryDeadline":"%s",
								"deliveryAddress":{"addressLine1":"25 Mount Road","city":"Chennai","state":"TN","postalCode":"600006","country":"India","latitude":13.0650,"longitude":80.2550}}
								""", deadline)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		Long p2Id = extractLongField(p2Json, "id");
		String p2Tracking = extractStringField(p2Json, "trackingNumber");

		// IDOR check: Customer B cannot view Customer A's parcel
		mockMvc.perform(get("/api/parcels/" + p1Id)
						.header("Authorization", "Bearer " + custBToken))
				.andExpect(status().isForbidden());

		// Public tracking returns minimized non-PII data
		mockMvc.perform(get("/api/tracking/" + p1Tracking))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.trackingNumber").value(p1Tracking))
				.andExpect(jsonPath("$.destinationCity").value("Chennai"))
				.andExpect(jsonPath("$.recipientPhone").doesNotExist());

		// 7. Member 3: Generate DBSCAN clusters, assign to Driver 1 & Vehicle 1, optimize route & confirm dispatch
		String clusterRes = mockMvc.perform(post("/api/clusters/generate")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.clustersCreated").value(1))
				.andExpect(jsonPath("$.parcelsClustered").value(2))
				.andReturn().getResponse().getContentAsString();
		Long clusterId = extractFirstNestedId(clusterRes, "clusters");

		String asgJson = mockMvc.perform(post("/api/assignments")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"clusterId":%d,"driverId":%d,"vehicleId":%d}
								""", clusterId, drv1Id, veh1Id)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.assignedParcelsCount").value(2))
				.andReturn().getResponse().getContentAsString();
		Long asg1Id = extractLongField(asgJson, "id");

		mockMvc.perform(post("/api/routes/optimize/" + asg1Id)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.orderedStops", hasSize(2)));

		mockMvc.perform(post("/api/dispatch/" + asg1Id + "/confirm")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DISPATCHED"));

		// 8. Member 4: Driver 1 starts route and delivers Parcel 1 with POD
		mockMvc.perform(post("/api/driver-operations/deliveries/" + p1Id + "/progress")
						.header("Authorization", "Bearer " + drv1Token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"action":"ROUTE_STARTED","location":"Chennai Hub"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.parcelStatus").value("OUT_FOR_DELIVERY"));

		// POD without recipient confirmation fails
		mockMvc.perform(post("/api/driver-operations/deliveries/" + p1Id + "/progress")
						.header("Authorization", "Bearer " + drv1Token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"action":"DELIVERED","recipientName":"Recip One","recipientConfirmed":false}
								"""))
				.andExpect(status().isBadRequest());

		// Valid POD completes delivery and exposes POD on Member 2 Parcel Details
		mockMvc.perform(post("/api/driver-operations/deliveries/" + p1Id + "/progress")
						.header("Authorization", "Bearer " + drv1Token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"action":"DELIVERED","recipientName":"Recip One","recipientConfirmed":true,"remarks":"Signed at gate"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.parcelStatus").value("DELIVERED"));

		mockMvc.perform(get("/api/parcels/" + p1Id)
						.header("Authorization", "Bearer " + custAToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DELIVERED"))
				.andExpect(jsonPath("$.proofOfDelivery.recipientName").value("Recip One"));

		// 9. Driver 1 reports breakdown -> Member 3 recommends Driver 2 + Vehicle 2 -> Admin approves reassignment
		String incJson = mockMvc.perform(post("/api/incidents")
						.header("Authorization", "Bearer " + drv1Token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"incidentType":"VEHICLE_BREAKDOWN","severity":"HIGH","description":"Engine overheated",
								"assignmentId":%d,"location":"Anna Salai","blocksDelivery":true}
								""", asg1Id)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("REPORTED"))
				.andReturn().getResponse().getContentAsString();
		Long incId = extractLongField(incJson, "id");

		mockMvc.perform(get("/api/reassignments/recommendations/" + incId)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.remainingParcelCount").value(1))
				.andExpect(jsonPath("$.candidates[0].driverId").value(drv2Id));

		String reasgJson = mockMvc.perform(post("/api/reassignments")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("""
								{"incidentId":%d,"originalAssignmentId":%d,"proposedDriverId":%d,"proposedVehicleId":%d,"reason":"Breakdown transfer"}
								""", incId, asg1Id, drv2Id, veh2Id)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn().getResponse().getContentAsString();
		Long reasgId = extractLongField(reasgJson, "id");

		mockMvc.perform(post("/api/reassignments/" + reasgId + "/approve")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"adminRemarks":"Approved recovery transfer"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"))
				.andExpect(jsonPath("$.proposedDriverId").value(drv2Id));

		// Parcel 2 keeps original tracking number, now assigned to Driver 2
		mockMvc.perform(get("/api/parcels/" + p2Id)
						.header("Authorization", "Bearer " + custAToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.trackingNumber").value(p2Tracking))
				.andExpect(jsonPath("$.status").value("REASSIGNED"))
				.andExpect(jsonPath("$.currentDriverId").value(drv2Id));

		// Driver 2 delivers Parcel 2 with POD
		mockMvc.perform(post("/api/driver-operations/deliveries/" + p2Id + "/progress")
						.header("Authorization", "Bearer " + drv2Token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"action":"DELIVERED","recipientName":"Recip Two","recipientConfirmed":true,"remarks":"Handed over"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.parcelStatus").value("DELIVERED"));

		// 10. Logout invalidates JWT
		mockMvc.perform(post("/api/auth/logout")
						.header("Authorization", "Bearer " + custAToken))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/customer/dashboard")
						.header("Authorization", "Bearer " + custAToken))
				.andExpect(status().isUnauthorized());

		assertNotNull(drv1Res);
	}

	private String loginAndGetToken(String identifier, String password, String role) throws Exception {
		String body = String.format("""
				{"identifier":"%s","password":"%s","role":"%s"}
				""", identifier, password, role);
		String res = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return extractStringField(res, "token");
	}

	private Long extractLongField(String json, String field) {
		var m = java.util.regex.Pattern.compile("\"" + field + "\"\\s*:\\s*(\\d+)").matcher(json);
		assertTrue(m.find(), "Missing numeric field " + field + " in " + json);
		return Long.parseLong(m.group(1));
	}

	private String extractStringField(String json, String field) {
		var m = java.util.regex.Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
		assertTrue(m.find(), "Missing string field " + field + " in " + json);
		return m.group(1);
	}

	private Long extractFirstNestedId(String json, String arrayField) {
		int idx = json.indexOf("\"" + arrayField + "\"");
		assertTrue(idx >= 0, "Missing array " + arrayField);
		return extractLongField(json.substring(idx), "id");
	}

	private Long extractIdForField(String json, String matchField, String matchValue) {
		int idx = json.indexOf("\"" + matchField + "\":\"" + matchValue + "\"");
		assertTrue(idx >= 0, "Missing " + matchField + "=" + matchValue + " in " + json);
		int objStart = json.lastIndexOf('{', idx);
		return extractLongField(json.substring(objStart, idx), "id");
	}
}
