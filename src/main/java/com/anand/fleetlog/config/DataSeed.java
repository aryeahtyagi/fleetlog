package com.anand.fleetlog.config;

import com.anand.fleetlog.domain.*;
import com.anand.fleetlog.repo.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
@Order(0)
public class DataSeed implements CommandLineRunner {

  private static final String[] COLORS = {
    "#bf4e0a", "#1059a0", "#2d6a10", "#a06010", "#922828", "#4a2d8f", "#0f7a6e"
  };

  private final AppUserRepository userRepository;
  private final PartyRepository partyRepository;
  private final VehicleMasterRepository vehicleRepository;
  private final OwnerMasterRepository ownerRepository;
  private final ConfirmedLoadRepository loadRepository;
  private final VehicleEnquiryRepository enquiryRepository;
  private final PasswordEncoder passwordEncoder;

  public DataSeed(
      AppUserRepository userRepository,
      PartyRepository partyRepository,
      VehicleMasterRepository vehicleRepository,
      OwnerMasterRepository ownerRepository,
      ConfirmedLoadRepository loadRepository,
      VehicleEnquiryRepository enquiryRepository,
      PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.partyRepository = partyRepository;
    this.vehicleRepository = vehicleRepository;
    this.ownerRepository = ownerRepository;
    this.loadRepository = loadRepository;
    this.enquiryRepository = enquiryRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public void run(String... args) {
    if (userRepository.count() > 0) {
      return;
    }

    var admin =
        new AppUser(
            "admin",
            passwordEncoder.encode("admin123"),
            "Admin",
            UserRole.ADMIN,
            COLORS[0]);
    userRepository.save(admin);

    AppUser emp1 =
        new AppUser(
            "emp1", passwordEncoder.encode("emp123"), "Employee 1", UserRole.EMPLOYEE, COLORS[1]);
    AppUser emp2 =
        new AppUser(
            "emp2", passwordEncoder.encode("emp123"), "Employee 2", UserRole.EMPLOYEE, COLORS[2]);
    userRepository.save(emp1);
    userRepository.save(emp2);

    partyRepository.save(new Party("ABC Traders"));
    partyRepository.save(new Party("Shree Logistics"));
    partyRepository.save(new Party("Om Freight"));
    partyRepository.save(new Party("RK Enterprises"));
    partyRepository.save(new Party("National Transport"));

    vehicleRepository.save(new VehicleMaster("MH12AB-1234", "9123456789", "Ramesh Kumar"));
    vehicleRepository.save(new VehicleMaster("GJ05CD-5678", "9111222333", "Suresh Patel"));
    vehicleRepository.save(new VehicleMaster("RJ14EF-9012", "9444555666", "Vijay Singh"));

    ownerRepository.save(new OwnerMaster("9123456789", "Ramesh Kumar"));
    ownerRepository.save(new OwnerMaster("9111222333", "Suresh Patel"));
    ownerRepository.save(new OwnerMaster("9444555666", "Vijay Singh"));
    ownerRepository.save(new OwnerMaster("9876500001", "Pradeep Sharma"));
    ownerRepository.save(new OwnerMaster("9876500002", "Anil Gupta"));

    var l1 = new ConfirmedLoad();
    l1.setLoadDate(LocalDate.of(2026, 1, 17));
    l1.setVehicle("MH12AB-1234");
    l1.setTonnage("20");
    l1.setFromPlace("Mumbai");
    l1.setToPlace("Delhi");
    l1.setRate("1800");
    l1.setRateType("pmt");
    l1.setMargin("200");
    l1.setParty("ABC Traders");
    l1.setAdvance("₹20,000");
    l1.setBalance("To Pay");
    l1.setDriverContact("9876543210");
    l1.setDriverName("Raju Yadav");
    l1.setOwnerContact("9123456789");
    l1.setOwnerName("Ramesh Kumar");
    l1.setRecordedBy(emp1);
    l1.setCreatedAt(Instant.now());
    loadRepository.save(l1);

    var l2 = new ConfirmedLoad();
    l2.setLoadDate(LocalDate.of(2026, 1, 17));
    l2.setVehicle("GJ05CD-5678");
    l2.setTonnage("15");
    l2.setFromPlace("Ahmedabad");
    l2.setToPlace("Pune");
    l2.setRate("1600");
    l2.setRateType("pmt");
    l2.setMargin("150");
    l2.setParty("Shree Logistics");
    l2.setAdvance("₹10,000");
    l2.setBalance("Return");
    l2.setDriverContact("9988776655");
    l2.setDriverName("Mahesh Patel");
    l2.setOwnerContact("9111222333");
    l2.setOwnerName("Suresh Patel");
    l2.setRecordedBy(emp2);
    l2.setCreatedAt(Instant.now());
    l2.setFlagged(true);
    l2.setFlagType("Payment");
    loadRepository.save(l2);
    new FlagComment(
        l2,
        emp2,
        "Advance cheque bounced. Called party, said will reissue by Friday.",
        Instant.now().minus(2, ChronoUnit.DAYS));
    new FlagComment(
        l2,
        admin,
        "Follow up done. Party confirmed new cheque dispatched.",
        Instant.now().minus(1, ChronoUnit.DAYS));
    loadRepository.save(l2);

    var l3 = new ConfirmedLoad();
    l3.setLoadDate(LocalDate.of(2026, 1, 15));
    l3.setVehicle("RJ14EF-9012");
    l3.setTonnage("25");
    l3.setFromPlace("Jaipur");
    l3.setToPlace("Hyderabad");
    l3.setRate("2200");
    l3.setRateType("pmt");
    l3.setMargin("300");
    l3.setParty("Om Freight");
    l3.setAdvance("₹30,000");
    l3.setBalance("To Pay");
    l3.setDriverContact("9765432100");
    l3.setDriverName("Sunil Singh");
    l3.setOwnerContact("9444555666");
    l3.setOwnerName("Vijay Singh");
    l3.setRecordedBy(admin);
    l3.setCreatedAt(Instant.now());
    loadRepository.save(l3);

    var q1 = new VehicleEnquiry();
    q1.setEnquiryDate(LocalDate.of(2026, 1, 18));
    q1.setVehicle("DL09GH-3456");
    q1.setTonnage("18");
    q1.setDriverContact("9871234567");
    q1.setLocation("Delhi");
    q1.setDestination("Kolkata");
    q1.setRecordedBy(emp1);
    q1.setStatus("open");
    q1.setCreatedAt(Instant.now());
    enquiryRepository.save(q1);
  }
}
