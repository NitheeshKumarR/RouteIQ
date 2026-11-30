-- ============================================================
-- V1__init_schema.sql
-- RouteIQ – initial schema for Member 2 (Parcel & Customer)
-- Compatible with Neon PostgreSQL.
-- ============================================================

-- ── Users (owned by Member 1 – Nitheesh) ────────────────────
-- Minimal stub so Member 2's foreign keys compile before
-- Nitheesh's full auth module lands.
CREATE TABLE IF NOT EXISTS users (
    id          BIGSERIAL PRIMARY KEY,
    email       VARCHAR(255) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    full_name   VARCHAR(100),
    role        VARCHAR(30)  NOT NULL DEFAULT 'CUSTOMER',
                             -- CUSTOMER | DRIVER | ADMIN
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ── Parcels ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS parcels (
    id              BIGSERIAL    PRIMARY KEY,
    tracking_id     VARCHAR(20)  NOT NULL UNIQUE,
                                 -- Server-generated, permanent (e.g. RIQ-XXXXXXXX)
    customer_id     BIGINT       NOT NULL REFERENCES users(id),
                                 -- The account that created the order

    -- Recipient (the person who receives the parcel – may differ from customer)
    recipient_name  VARCHAR(100) NOT NULL,
    recipient_phone VARCHAR(20),

    -- Delivery address captured at order time (snapshot – not tied to customer profile)
    delivery_street VARCHAR(300) NOT NULL,
    delivery_city   VARCHAR(80)  NOT NULL,
    delivery_state  VARCHAR(80),
    delivery_postal VARCHAR(20),
    delivery_country VARCHAR(60) NOT NULL DEFAULT 'India',

    -- Parcel attributes
    weight_kg       NUMERIC(8,3) NOT NULL CHECK (weight_kg > 0),
    description     VARCHAR(500),

    -- Delivery deadline stored with timezone
    deadline        TIMESTAMPTZ  NOT NULL,

    -- Current status – must match ParcelStatus enum
    status          VARCHAR(30)  NOT NULL DEFAULT 'CREATED',

    -- Assigned driver (NULL until Member 3 dispatches)
    assigned_driver_id  BIGINT   REFERENCES users(id),
    assigned_driver_name VARCHAR(100),

    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_parcels_customer    ON parcels(customer_id);
CREATE INDEX IF NOT EXISTS idx_parcels_status      ON parcels(status);
CREATE INDEX IF NOT EXISTS idx_parcels_tracking_id ON parcels(tracking_id);

-- ── Tracking events ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tracking_events (
    id          BIGSERIAL    PRIMARY KEY,
    parcel_id   BIGINT       NOT NULL REFERENCES parcels(id),
    event_type  VARCHAR(50)  NOT NULL,
                             -- STATUS_CHANGE | ASSIGNMENT | REASSIGNMENT | NOTE
    status      VARCHAR(30)  NOT NULL,
                             -- The parcel status when this event was recorded
    description VARCHAR(500) NOT NULL,
    occurred_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    source      VARCHAR(50)  NOT NULL DEFAULT 'SYSTEM'
                             -- SYSTEM | DRIVER | MANAGER | CUSTOMER
);

CREATE INDEX IF NOT EXISTS idx_tracking_parcel ON tracking_events(parcel_id, occurred_at DESC);
