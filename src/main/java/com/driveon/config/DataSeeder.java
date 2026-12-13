package com.driveon.config;

import com.driveon.entity.*;
import com.driveon.model.*;
import com.driveon.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seeds initial pricing, admin, customers, 12 polymorphic vehicles,
 * sample bookings, payments, rental history, maintenance records, and reviews.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final PricingRepository pricingRepository;
    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final RentalHistoryRepository rentalHistoryRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(PricingRepository pricingRepository,
                      UserRepository userRepository,
                      AdminRepository adminRepository,
                      CustomerRepository customerRepository,
                      VehicleRepository vehicleRepository,
                      BookingRepository bookingRepository,
                      PaymentRepository paymentRepository,
                      RentalHistoryRepository rentalHistoryRepository,
                      MaintenanceRecordRepository maintenanceRecordRepository,
                      ReviewRepository reviewRepository,
                      PasswordEncoder passwordEncoder) {
        this.pricingRepository = pricingRepository;
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.rentalHistoryRepository = rentalHistoryRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedPricing();
        Admin admin = seedAdmin();
        List<Customer> customers = seedCustomers();
        List<Vehicle> vehicles = seedVehicles();
        seedBookingsAndHistory(customers, vehicles);
    }

    private void seedPricing() {
        if (pricingRepository.count() > 0) return;

        pricingRepository.saveAll(List.of(
                new Pricing(VehicleCategory.CAR, BigDecimal.valueOf(250), BigDecimal.valueOf(2500),
                        BigDecimal.valueOf(5000), BigDecimal.ZERO, BigDecimal.valueOf(150), BigDecimal.valueOf(300)),
                new Pricing(VehicleCategory.SCOOTER, BigDecimal.valueOf(40), BigDecimal.valueOf(400),
                        BigDecimal.valueOf(1000), BigDecimal.ZERO, BigDecimal.valueOf(30), BigDecimal.valueOf(60)),
                new Pricing(VehicleCategory.MOTORCYCLE, BigDecimal.valueOf(80), BigDecimal.valueOf(800),
                        BigDecimal.valueOf(2000), BigDecimal.ZERO, BigDecimal.valueOf(50), BigDecimal.valueOf(100)),
                new Pricing(VehicleCategory.ELECTRIC_VEHICLE, BigDecimal.valueOf(200), BigDecimal.valueOf(1800),
                        BigDecimal.valueOf(3500), BigDecimal.valueOf(5), BigDecimal.valueOf(100), BigDecimal.valueOf(220))
        ));
    }

    private Admin seedAdmin() {
        return adminRepository.findByEmailIgnoreCase("admin@driveon.com").orElseGet(() -> {
            Admin admin = new Admin(
                    "Vikramaditya Rao",
                    "admin@driveon.com",
                    "9876500001",
                    passwordEncoder.encode("Admin@123"),
                    "FLEET_DIRECTOR"
            );
            return adminRepository.save(admin);
        });
    }

    private List<Customer> seedCustomers() {
        if (customerRepository.count() > 0) {
            return customerRepository.findAll();
        }
        Customer c1 = new Customer(
                "Aarav Sharma",
                "aarav@driveon.com",
                "9876543210",
                passwordEncoder.encode("Customer@123"),
                "KA01-2021-0048219",
                "42 Indiranagar 100ft Road, Bengaluru, Karnataka"
        );
        Customer c2 = new Customer(
                "Priya Nair",
                "priya@driveon.com",
                "9845012345",
                passwordEncoder.encode("Customer@123"),
                "MH02-2020-0091834",
                "18 Marine Drive, Mumbai, Maharashtra"
        );
        return customerRepository.saveAll(List.of(c1, c2));
    }

    private List<Vehicle> seedVehicles() {
        if (vehicleRepository.count() > 0) {
            return vehicleRepository.findAll();
        }

        // 3 Cars
        Car car1 = new Car("Hyundai", "Creta SX", "KA01MX4521", FuelType.PETROL, 17.5, true,
                BigDecimal.valueOf(250), BigDecimal.valueOf(2500), BigDecimal.valueOf(5000), 5, TransmissionType.AUTOMATIC);
        car1.setColor("Abyss Black");
        car1.setYearOfManufacture(2025);
        car1.setCurrentOdometer(14250);
        car1.setPreviousOdometer(13900);
        car1.setTotalDistanceTravelled(14250);
        car1.setLastServiceDate(LocalDate.now().minusMonths(2));
        car1.setNextServiceDue(20000);
        car1.setImageUrl("/images/car-creta.svg");
        car1.setGalleryImages("/images/car-creta.svg,/images/car-city.svg,/images/car-xuv.svg");
        car1.setDescription("Feature-packed panoramic sunroof SUV ideal for family road trips and highway cruising.");

        Car car2 = new Car("Honda", "City ZX", "KA03AB8812", FuelType.HYBRID, 26.5, true,
                BigDecimal.valueOf(240), BigDecimal.valueOf(2400), BigDecimal.valueOf(5000), 5, TransmissionType.AUTOMATIC);
        car2.setColor("Platinum White");
        car2.setYearOfManufacture(2025);
        car2.setCurrentOdometer(9800);
        car2.setPreviousOdometer(9550);
        car2.setTotalDistanceTravelled(9800);
        car2.setLastServiceDate(LocalDate.now().minusMonths(1));
        car2.setNextServiceDue(15000);
        car2.setImageUrl("/images/car-city.svg");
        car2.setGalleryImages("/images/car-city.svg,/images/car-creta.svg");
        car2.setDescription("Executive e:HEV hybrid sedan delivering ultra-smooth acceleration and exceptional fuel economy.");

        Car car3 = new Car("Mahindra", "XUV700 AX7", "KA05CD3190", FuelType.DIESEL, 16.0, true,
                BigDecimal.valueOf(320), BigDecimal.valueOf(3200), BigDecimal.valueOf(6000), 7, TransmissionType.MANUAL);
        car3.setColor("Midnight Navy");
        car3.setYearOfManufacture(2024);
        car3.setCurrentOdometer(22100);
        car3.setPreviousOdometer(21700);
        car3.setTotalDistanceTravelled(22100);
        car3.setLastServiceDate(LocalDate.now().minusMonths(3));
        car3.setNextServiceDue(25000);
        car3.setImageUrl("/images/car-xuv.svg");
        car3.setGalleryImages("/images/car-xuv.svg,/images/car-creta.svg");
        car3.setDescription("7-seater flagship SUV with ADAS safety suite and commanding road presence.");

        // 3 Scooters
        Scooter sc1 = new Scooter("Honda", "Activa 6G", "KA01SC1021", FuelType.PETROL, 50.0, true,
                BigDecimal.valueOf(40), BigDecimal.valueOf(400), BigDecimal.valueOf(1000), 110);
        sc1.setColor("Pearl Blue");
        sc1.setYearOfManufacture(2025);
        sc1.setCurrentOdometer(4200);
        sc1.setPreviousOdometer(4120);
        sc1.setTotalDistanceTravelled(4200);
        sc1.setLastServiceDate(LocalDate.now().minusWeeks(6));
        sc1.setNextServiceDue(6000);
        sc1.setImageUrl("/images/scooter-activa.svg");
        sc1.setGalleryImages("/images/scooter-activa.svg,/images/scooter-ntorq.svg");
        sc1.setDescription("Effortless city commuter with silent start and spacious under-seat storage.");

        Scooter sc2 = new Scooter("TVS", "NTorq 125 Race", "KA02SC4439", FuelType.PETROL, 45.0, true,
                BigDecimal.valueOf(45), BigDecimal.valueOf(450), BigDecimal.valueOf(1000), 125);
        sc2.setColor("Stealth Navy");
        sc2.setYearOfManufacture(2025);
        sc2.setCurrentOdometer(3150);
        sc2.setPreviousOdometer(3090);
        sc2.setTotalDistanceTravelled(3150);
        sc2.setLastServiceDate(LocalDate.now().minusMonths(1));
        sc2.setNextServiceDue(5000);
        sc2.setImageUrl("/images/scooter-ntorq.svg");
        sc2.setGalleryImages("/images/scooter-ntorq.svg,/images/scooter-activa.svg");
        sc2.setDescription("Sporty connected scooter with crisp throttle response and digital telemetry cluster.");

        Scooter sc3 = new Scooter("Suzuki", "Access 125", "KA04SC7781", FuelType.PETROL, 52.0, true,
                BigDecimal.valueOf(42), BigDecimal.valueOf(420), BigDecimal.valueOf(1000), 125);
        sc3.setColor("Metallic Silver");
        sc3.setYearOfManufacture(2024);
        sc3.setCurrentOdometer(6100);
        sc3.setPreviousOdometer(5980);
        sc3.setTotalDistanceTravelled(6100);
        sc3.setLastServiceDate(LocalDate.now().minusMonths(2));
        sc3.setNextServiceDue(8000);
        sc3.setImageUrl("/images/scooter-access.svg");
        sc3.setGalleryImages("/images/scooter-access.svg,/images/scooter-activa.svg");
        sc3.setDescription("Lightweight retro-modern scooter built for agile urban errands and daily commutes.");

        // 3 Motorcycles
        Motorcycle m1 = new Motorcycle("Royal Enfield", "Classic 350", "KA01MC9012", FuelType.PETROL, 35.0, true,
                BigDecimal.valueOf(85), BigDecimal.valueOf(850), BigDecimal.valueOf(2000), 349);
        m1.setColor("Chrome Bronze");
        m1.setYearOfManufacture(2025);
        m1.setCurrentOdometer(8400);
        m1.setPreviousOdometer(8150);
        m1.setTotalDistanceTravelled(8400);
        m1.setLastServiceDate(LocalDate.now().minusMonths(2));
        m1.setNextServiceDue(10000);
        m1.setImageUrl("/images/moto-classic.svg");
        m1.setGalleryImages("/images/moto-classic.svg,/images/moto-duke.svg");
        m1.setDescription("Iconic thumper cruiser engineered for weekend getaways and effortless torque.");

        Motorcycle m2 = new Motorcycle("Yamaha", "MT-15 V2", "KA03MC5518", FuelType.PETROL, 46.0, true,
                BigDecimal.valueOf(80), BigDecimal.valueOf(800), BigDecimal.valueOf(2000), 155);
        m2.setColor("Cyan Storm");
        m2.setYearOfManufacture(2025);
        m2.setCurrentOdometer(5200);
        m2.setPreviousOdometer(5050);
        m2.setTotalDistanceTravelled(5200);
        m2.setLastServiceDate(LocalDate.now().minusWeeks(5));
        m2.setNextServiceDue(8000);
        m2.setImageUrl("/images/moto-mt15.svg");
        m2.setGalleryImages("/images/moto-mt15.svg,/images/moto-duke.svg");
        m2.setDescription("Sharp streetfighter with USD forks, traction control, and liquid-cooled VVA performance.");

        Motorcycle m3 = new Motorcycle("KTM", "Duke 250", "KA05MC2204", FuelType.PETROL, 32.0, true,
                BigDecimal.valueOf(95), BigDecimal.valueOf(950), BigDecimal.valueOf(2500), 249);
        m3.setColor("Electric Orange");
        m3.setYearOfManufacture(2024);
        m3.setCurrentOdometer(7600);
        m3.setPreviousOdometer(7400);
        m3.setTotalDistanceTravelled(7600);
        m3.setLastServiceDate(LocalDate.now().minusMonths(1));
        m3.setNextServiceDue(10000);
        m3.setImageUrl("/images/moto-duke.svg");
        m3.setGalleryImages("/images/moto-duke.svg,/images/moto-mt15.svg");
        m3.setDescription("Razor-sharp naked sportbike with quickshifter and agile trellis chassis.");

        // 3 Electric Vehicles
        ElectricVehicle ev1 = new ElectricVehicle("Tata", "Nexon.ev Empowered", "KA01EV7701",
                465.0, true, BigDecimal.valueOf(200), BigDecimal.valueOf(1800), BigDecimal.valueOf(3500), 40.5, 465);
        ev1.setColor("Intensi Teal");
        ev1.setYearOfManufacture(2025);
        ev1.setCurrentOdometer(6300);
        ev1.setPreviousOdometer(6100);
        ev1.setTotalDistanceTravelled(6300);
        ev1.setLastServiceDate(LocalDate.now().minusMonths(1));
        ev1.setNextServiceDue(15000);
        ev1.setImageUrl("/images/ev-nexon.svg");
        ev1.setGalleryImages("/images/ev-nexon.svg,/images/ev-zs.svg");
        ev1.setDescription("Zero-emission long-range electric SUV with fast DC charging and connected cockpit.");

        ElectricVehicle ev2 = new ElectricVehicle("MG", "ZS EV Exclusive", "KA03EV8890",
                461.0, true, BigDecimal.valueOf(220), BigDecimal.valueOf(2000), BigDecimal.valueOf(4000), 50.3, 461);
        ev2.setColor("Ferris White");
        ev2.setYearOfManufacture(2025);
        ev2.setCurrentOdometer(4800);
        ev2.setPreviousOdometer(4650);
        ev2.setTotalDistanceTravelled(4800);
        ev2.setLastServiceDate(LocalDate.now().minusWeeks(3));
        ev2.setNextServiceDue(15000);
        ev2.setImageUrl("/images/ev-zs.svg");
        ev2.setGalleryImages("/images/ev-zs.svg,/images/ev-nexon.svg");
        ev2.setDescription("Premium electric crossover with panoramic skyroof, regenerative braking, and whisper-quiet cabin.");

        ElectricVehicle ev3 = new ElectricVehicle("Ather", "450X Pro", "KA01EV1144",
                150.0, true, BigDecimal.valueOf(60), BigDecimal.valueOf(550), BigDecimal.valueOf(1500), 3.7, 150);
        ev3.setColor("Space Grey");
        ev3.setYearOfManufacture(2025);
        ev3.setCurrentOdometer(2100);
        ev3.setPreviousOdometer(2040);
        ev3.setTotalDistanceTravelled(2100);
        ev3.setLastServiceDate(LocalDate.now().minusWeeks(4));
        ev3.setNextServiceDue(10000);
        ev3.setImageUrl("/images/ev-ather.svg");
        ev3.setGalleryImages("/images/ev-ather.svg,/images/ev-nexon.svg");
        ev3.setDescription("Smart electric two-wheeler with Warp mode acceleration, Google Maps navigation, and fast grid charging.");

        return vehicleRepository.saveAll(List.of(
                car1, car2, car3, sc1, sc2, sc3, m1, m2, m3, ev1, ev2, ev3
        ));
    }

    private void seedBookingsAndHistory(List<Customer> customers, List<Vehicle> vehicles) {
        if (bookingRepository.count() > 0 || customers.isEmpty() || vehicles.size() < 10) return;

        Customer c1 = customers.get(0);
        Customer c2 = customers.size() > 1 ? customers.get(1) : c1;

        Vehicle car1 = vehicles.get(0);
        Vehicle ev1 = vehicles.get(9);
        Vehicle moto1 = vehicles.get(6);

        // 1. Completed historical booking + Payment + RentalHistory + Review
        Booking completed = new Booking();
        completed.setBookingCode("DRV-2026-1001");
        completed.setCustomer(c1);
        completed.setVehicle(car1);
        completed.setStartDateTime(LocalDateTime.now().minusDays(10));
        completed.setEndDateTime(LocalDateTime.now().minusDays(8));
        completed.setRentalType(RentalType.DAILY);
        completed.setDurationUnits(2);
        completed.setBaseRentalAmount(BigDecimal.valueOf(5000));
        completed.setAdditionalCharges(BigDecimal.valueOf(150));
        completed.setDiscountAmount(BigDecimal.ZERO);
        completed.setSecurityDeposit(BigDecimal.valueOf(5000));
        completed.setTotalAmount(BigDecimal.valueOf(10150));
        completed.setBookingStatus(BookingStatus.COMPLETED);
        completed.setPaymentStatus(PaymentStatus.PAID);
        completed.setPickupOdometer(13900.0);
        completed.setReturnOdometer(14250.0);
        completed.setNotes("Weekend Coorg trip");
        Booking savedCompleted = bookingRepository.save(completed);

        Payment p1 = new Payment();
        p1.setTransactionId("TXN-SEED1001");
        p1.setBooking(savedCompleted);
        p1.setCustomer(c1);
        p1.setAmount(savedCompleted.getTotalAmount());
        p1.setPaymentMethod(PaymentMethod.UPI);
        p1.setPaymentStatus(PaymentStatus.PAID);
        p1.setPaymentReference("aarav@okaxis");
        p1.setPaidAt(LocalDateTime.now().minusDays(10));
        paymentRepository.save(p1);

        RentalHistory rh = new RentalHistory();
        rh.setBooking(savedCompleted);
        rh.setCustomer(c1);
        rh.setVehicle(car1);
        rh.setPickupOdometer(13900.0);
        rh.setReturnOdometer(14250.0);
        rh.setDistanceTravelled(350.0);
        rh.setCompletedAt(LocalDateTime.now().minusDays(8));
        rh.setRemarks("Returned in spotless condition");
        rentalHistoryRepository.save(rh);

        // 2. Second completed booking (EV) for richer dashboard revenue charts
        Booking completedEv = new Booking();
        completedEv.setBookingCode("DRV-2026-1002");
        completedEv.setCustomer(c2);
        completedEv.setVehicle(ev1);
        completedEv.setStartDateTime(LocalDateTime.now().minusDays(5));
        completedEv.setEndDateTime(LocalDateTime.now().minusDays(4));
        completedEv.setRentalType(RentalType.DAILY);
        completedEv.setDurationUnits(1);
        completedEv.setBaseRentalAmount(BigDecimal.valueOf(1800));
        completedEv.setAdditionalCharges(BigDecimal.valueOf(100));
        completedEv.setDiscountAmount(BigDecimal.valueOf(90));
        completedEv.setSecurityDeposit(BigDecimal.valueOf(3500));
        completedEv.setTotalAmount(BigDecimal.valueOf(5310));
        completedEv.setBookingStatus(BookingStatus.COMPLETED);
        completedEv.setPaymentStatus(PaymentStatus.PAID);
        completedEv.setPickupOdometer(6100.0);
        completedEv.setReturnOdometer(6300.0);
        completedEv.setNotes("City corporate commute");
        Booking savedEv = bookingRepository.save(completedEv);

        Payment p2 = new Payment();
        p2.setTransactionId("TXN-SEED1002");
        p2.setBooking(savedEv);
        p2.setCustomer(c2);
        p2.setAmount(savedEv.getTotalAmount());
        p2.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        p2.setPaymentStatus(PaymentStatus.PAID);
        p2.setPaymentReference("SIM-CARD-4242");
        p2.setPaidAt(LocalDateTime.now().minusDays(5));
        paymentRepository.save(p2);

        RentalHistory rh2 = new RentalHistory();
        rh2.setBooking(savedEv);
        rh2.setCustomer(c2);
        rh2.setVehicle(ev1);
        rh2.setPickupOdometer(6100.0);
        rh2.setReturnOdometer(6300.0);
        rh2.setDistanceTravelled(200.0);
        rh2.setCompletedAt(LocalDateTime.now().minusDays(4));
        rh2.setRemarks("85% battery on return");
        rentalHistoryRepository.save(rh2);

        // 3. Seed maintenance record
        MaintenanceRecord mr = new MaintenanceRecord();
        mr.setVehicle(car1);
        mr.setServiceDate(LocalDate.now().minusMonths(2));
        mr.setServiceCost(BigDecimal.valueOf(4800));
        mr.setDescription("Periodic 10,000 km inspection, synthetic oil change & brake pad check");
        mr.setOdometerAtService(10000.0);
        mr.setNextServiceDueOdometer(20000.0);
        mr.setStatus("COMPLETED");
        maintenanceRecordRepository.save(mr);

        // 4. Seed customer reviews
        Review r1 = new Review();
        r1.setVehicle(car1);
        r1.setCustomer(c1);
        r1.setRating(5);
        r1.setComment("Super clean Creta, smooth automatic pickup, and transparent pricing!");
        reviewRepository.save(r1);

        Review r2 = new Review();
        r2.setVehicle(ev1);
        r2.setCustomer(c2);
        r2.setRating(5);
        r2.setComment("Loved the Nexon.ev range and instant torque. Seamless pickup experience.");
        reviewRepository.save(r2);

        // Leave all 12 vehicles available initially for seamless testing,
        // or mark one motorcycle? Keeping all 12 available initially makes testing easy,
        // and we have 2 completed bookings + payments + history + reviews ready!
        moto1.setLastServiceDate(LocalDate.now().minusMonths(2));
        vehicleRepository.save(moto1);
    }
}
