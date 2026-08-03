import java.util.*;

public class ParkingLotDemo {
    enum VehicleSize {MOTORCYCLE, COMPACT, LARGE};

    static abstract class Vehicle {
        final String number;
        final VehicleSize size;
        Vehicle(String number, VehicleSize size) {
            this.number = number;
            this.size = size;
        }
    }

    static class Motorcycle extends Vehicle {
        Motorcycle(String n) { super(n, VehicleSize.MOTORCYCLE); }
    }
    static class Car extends Vehicle {
        Car(String n) { super(n, VehicleSize.COMPACT); }
    }
    static class Truck extends Vehicle {
        Truck(String n) { super(n, VehicleSize.LARGE); }
    }

    static class ParkingSpot {
        final String id;
        final VehicleSize size;
        Vehicle parkedVehicle;
        ParkingSpot(String id, VehicleSize size) { this.id = id; this.size = size; }
        boolean isFree() { return parkedVehicle == null; }
        boolean canFit(Vehicle v) { return isFree() && this.size.ordinal() >= v.size.ordinal(); }
    }

    static class Floor {
        final int level;
        final List<ParkingSpot> spots = new ArrayList<>();
        Floor(int level) { this.level = level; }
        ParkingSpot findSpotFor(Vehicle v) {
            for(ParkingSpot s : spots) if (s.canFit(v)) return s;
            return null;
        }
    }

    static class Ticket {
        final String id;
        final ParkingSpot spot;
        final Vehicle vehicle;
        final long entryTimeMillis;
        long exitTimeMillis;
        Ticket( String id, ParkingSpot spot, Vehicle vehicle, long entry) {
            this.id = id; this.spot = spot; this.vehicle = vehicle; this.entryTimeMillis = entry;
        }
    }

    interface PricingStrategy { double calculate(Ticket t); }

    static class HourlyPricing implements PricingStrategy {
        final double ratePerHour;
        HourlyPricing(double ratePerHour) { this.ratePerHour = ratePerHour;}
        public double calculate(Ticket t) {
            long ms = t.exitTimeMillis - t.entryTimeMillis;
            double hours = Math.ceil(ms/ 3600000.0);
            return (Math.max(1, hours) * ratePerHour);
        }
    }

    static class ParkingLot {
        final List<Floor> floors;
        final PricingStrategy pricingStrategy;
        final Map<String, Ticket> activeTickets = new HashMap<>();
        int ticketCounter = 0;
        ParkingLot(List<Floor> floors, PricingStrategy pricing) {
            this.floors = floors; this.pricingStrategy = pricing;
        }
        Ticket park(Vehicle v) {
            for (Floor f : floors) {
                ParkingSpot spot = f.findSpotFor(v);
                if (spot != null) {
                    spot.parkedVehicle = v;
                    Ticket t = new Ticket("T" + (++ticketCounter), spot, v, System.currentTimeMillis());
                    activeTickets.put(t.id, t);
                    System.out.println("PARKED " + v.number + " (" + v.size + ") at floor "
                            + f.level + " spot " + spot.id + " -> ticket " + t.id);
                    return t;
                }
            }
            System.out.println("REJECTED " + v.number + " -> LOT FULL for size " + v.size);
            return null;
        }
        double unpark(Ticket t) {
            t.exitTimeMillis = System.currentTimeMillis();
            t.spot.parkedVehicle = null;
            activeTickets.remove(t.id);
            double fee = pricingStrategy.calculate(t);
            System.out.println("UNPARKED " + t.vehicle.number + " from spot " + t.spot.id
                    + " -> fee = " + fee);
            return fee;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Floor f0 = new Floor(0);
        f0.spots.add(new ParkingSpot("M1", VehicleSize.MOTORCYCLE));
        f0.spots.add(new ParkingSpot("M2", VehicleSize.MOTORCYCLE));
        f0.spots.add(new ParkingSpot("C1", VehicleSize.COMPACT));
        f0.spots.add(new ParkingSpot("C2", VehicleSize.COMPACT));
        f0.spots.add(new ParkingSpot("L1", VehicleSize.LARGE));

        ParkingLot lot = new ParkingLot(List.of(f0), new HourlyPricing(50));

        System.out.println("--- 6 gaadiyan aati hain, capacity sirf 5 ---");
        Ticket t1 = lot.park(new Car("CAR-1"));
        lot.park(new Motorcycle("BIKE-1"));
        lot.park(new Truck("TRUCK-1"));
        lot.park(new Car("CAR-2"));
        lot.park(new Motorcycle("BIKE-2"));
        lot.park(new Truck("TRUCK-2"));

        System.out.println("--- CAR-1 nikalti hai (thodi der baad) ---");
        Thread.sleep(1000);
        lot.unpark(t1);

        System.out.println("--- ab TRUCK-2 dubara try ---");
        lot.park(new Car("CAR-3"));
    }
}