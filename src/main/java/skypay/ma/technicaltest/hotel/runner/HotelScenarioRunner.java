package skypay.ma.technicaltest.hotel.runner;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import skypay.ma.technicaltest.hotel.model.RoomType;
import skypay.ma.technicaltest.hotel.service.HotelService;

import java.time.LocalDate;

@Profile("hotel")
@Component
public class HotelScenarioRunner implements CommandLineRunner {

    private final HotelService hotelService;


    public HotelScenarioRunner(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @Override
    public void run(String... args) {
        System.out.println("========== RUNNING HOTEL TEST ==========");

        // Setup Data
        hotelService.setRoom(1, RoomType.STANDARD, 1000);
        hotelService.setRoom(2, RoomType.JUNIOR, 2000);
        hotelService.setRoom(3, RoomType.SUITE, 3000);

        hotelService.setUser(1, 5000);
        hotelService.setUser(2, 10000);

        // Execute Transactions
        System.out.println("--- Test 1 ---");
        hotelService.bookRoom(1, 2, LocalDate.of(2026, 6, 30), LocalDate.of(2026, 7, 7));

        // 4. User 1 booking reversed dates  -> Should FAIL (Invalid dates)
        System.out.println("--- Test 2 ---");
        hotelService.bookRoom(1, 2, LocalDate.of(2026, 7, 7), LocalDate.of(2026, 6, 30));

        // 5. User 1 bookings Room 1
        // 07/07 to 08/07 (1 night * 1000 = 1000). Balance 5000.
        // Result: SUCCESS. New Balance: 4000.
        System.out.println("--- Test 3 ---");
        hotelService.bookRoom(1, 1, LocalDate.of(2026, 7, 7), LocalDate.of(2026, 7, 8));

        // 6. User 2 booking Room 1
        // 07/07 to 09/07 (Overlap with previous booking on 07/07).
        // Result: FAIL (Room occupied).
        System.out.println("--- Test 4 ---");
        hotelService.bookRoom(2, 1, LocalDate.of(2026, 7, 7), LocalDate.of(2026, 7, 9));

        // 7. User 2 booking Room 3
        // 07/07 to 08/07 (1 night * 3000 = 3000). Balance 10000.
        // Result: SUCCESS. New Balance 7000.
        System.out.println("--- Test 5 ---");
        hotelService.bookRoom(2, 3, LocalDate.of(2026, 7, 7), LocalDate.of(2026, 7, 8));

        // 8. Update Room 1
        // Change Room 1 to Suite @ 10000.
        System.out.println("--- Test 6 ---");
        hotelService.setRoom(1, RoomType.SUITE, 10000);

        // 3. Print Results
        hotelService.printAll();
        hotelService.printAllUsers();
        System.out.println("========================================");
    }
}
