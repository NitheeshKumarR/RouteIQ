export type Status = 'Created' | 'In transit' | 'Delivered' | 'Delayed' | 'Cancelled';
export interface Parcel {
    id: string;
    recipient: string;
    address: string;
    city: string;
    weight: number;
    deadline: string;
    status: Status;
    driver: string;
    history: {
        status: Status;
        time: string;
        description: string;
    }[];
}
const day = (offset: number) => { const d = new Date(); d.setDate(d.getDate() + offset); return d.toISOString().slice(0, 10); };
const time = (hours: number) => new Date(Date.now() - hours * 3600000).toISOString();
export const initialParcels: Parcel[] = [
    { id: 'RIQ-102401', recipient: 'Manisha', address: '24, Anna Nagar, 2nd Avenue', city: 'Chennai', weight: 2.5, deadline: day(1), status: 'In transit', driver: 'Arjun R.', history: [{ status: 'Created', time: time(48), description: 'Parcel registered at the Chennai hub.' }, { status: 'In transit', time: time(4), description: 'Out for delivery with Arjun R.' }] },
    { id: 'RIQ-102402', recipient: 'Priya Sharma', address: '18, Indiranagar, 100 Feet Road', city: 'Bengaluru', weight: 1.2, deadline: day(1), status: 'Delayed', driver: 'Ravi S.', history: [{ status: 'Created', time: time(40), description: 'Parcel registered at the Bengaluru hub.' }, { status: 'In transit', time: time(7), description: 'Delivery route started.' }, { status: 'Delayed', time: time(1), description: 'Vehicle breakdown reported. Awaiting manager-approved reassignment.' }] },
    { id: 'RIQ-102403', recipient: 'Nitheesh Kumar', address: '24, Anna Nagar, 2nd Avenue', city: 'Chennai', weight: 0.8, deadline: day(-1), status: 'Delivered', driver: 'Meera K.', history: [{ status: 'Created', time: time(72), description: 'Parcel received at the delivery hub.' }, { status: 'In transit', time: time(30), description: 'Out for delivery.' }, { status: 'Delivered', time: time(25), description: 'Delivered to the recipient.' }] },
    { id: 'RIQ-102404', recipient: 'Rahul Menon', address: '42, Jubilee Hills, Road 10', city: 'Hyderabad', weight: 4, deadline: day(2), status: 'In transit', driver: 'Kiran M.', history: [{ status: 'Created', time: time(24), description: 'Parcel registered at the Hyderabad hub.' }, { status: 'In transit', time: time(3), description: 'Loaded onto the assigned delivery vehicle.' }] },
    { id: 'RIQ-102405', recipient: 'Ananya Patel', address: '9, T. Nagar, Usman Road', city: 'Chennai', weight: 1.5, deadline: day(3), status: 'Created', driver: 'Awaiting dispatch', history: [{ status: 'Created', time: time(2), description: 'Order received. Awaiting dispatch assignment.' }] },
    { id: 'RIQ-102406', recipient: 'Vikram Singh', address: '56, Koramangala, 5th Block', city: 'Bengaluru', weight: 3.2, deadline: day(-2), status: 'Delivered', driver: 'Dev P.', history: [{ status: 'Created', time: time(96), description: 'Parcel received at the delivery hub.' }, { status: 'Delivered', time: time(49), description: 'Delivered to the recipient.' }] },
];
