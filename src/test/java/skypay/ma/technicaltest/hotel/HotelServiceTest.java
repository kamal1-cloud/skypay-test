package skypay.ma.technicaltest.hotel;

import org.junit.jupiter.api.Test;
import skypay.ma.technicaltest.hotel.model.RoomType;
import skypay.ma.technicaltest.hotel.service.HotelService;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HotelServiceTest {

    @Test
    void hotel_scenario_shouldMatchExpectedResults_stepByStep() {
        HotelService hotelService = new HotelService();

        // Setup Data
        hotelService.setRoom(1, RoomType.STANDARD, 1000);
        hotelService.setRoom(2, RoomType.JUNIOR, 2000);
        hotelService.setRoom(3, RoomType.SUITE, 3000);

        hotelService.setUser(1, 5000);
        hotelService.setUser(2, 10000);

        // Initial state
        assertEquals(5000, userBalance(hotelService, 1));
        assertEquals(10000, userBalance(hotelService, 2));
        assertEquals(0, totalBookings(hotelService));

        // --- Test 1 ---
        // User 1 tries booking Room 2 from 30/06/2026 to 07/07/2026 (7 nights)
        // Cost would be 7 * 2000 = 14000 > 5000 => FAIL (insufficient funds)
        assertBookingFailsWithoutStateChange(
                hotelService,
                1, 2,
                LocalDate.of(2026, 6, 30),
                LocalDate.of(2026, 7, 7),
                5000,
                0
        );

        // --- Test 2 ---
        // Reversed dates => FAIL (invalid dates)
        assertBookingFailsWithoutStateChange(
                hotelService,
                1, 2,
                LocalDate.of(2026, 7, 7),
                LocalDate.of(2026, 6, 30),
                5000,
                0
        );

        // --- Test 3 ---
        // User 1 books Room 1 from 07/07 to 08/07 (1 night * 1000) => SUCCESS, new balance 4000
        assertBookingSucceedsWithExpectedBalance(
                hotelService,
                1, 1,
                LocalDate.of(2026, 7, 7),
                LocalDate.of(2026, 7, 8),
                4000,
                1
        );

        // --- Test 4 ---
        // User 2 tries booking Room 1 07/07 to 09/07 overlaps with existing booking (07/07..08/07) => FAIL
        assertBookingFailsWithoutStateChange(
                hotelService,
                2, 1,
                LocalDate.of(2026, 7, 7),
                LocalDate.of(2026, 7, 9),
                10000,
                1
        );

        // --- Test 5 ---
        // User 2 books Room 3 07/07 to 08/07 (1 night * 3000) => SUCCESS, new balance 7000
        assertBookingSucceedsWithExpectedBalance(
                hotelService,
                2, 3,
                LocalDate.of(2026, 7, 7),
                LocalDate.of(2026, 7, 8),
                7000,
                2
        );

        // --- Test 6 (Update) ---
        // Change Room 1 to Suite @ 10000 should update room price (and should NOT affect previous bookings/balances)
        hotelService.setRoom(1, RoomType.SUITE, 10000);
        assertEquals(10000, roomPricePerNight(hotelService, 1));

        // Previous booking cost must not be recalculated
        assertEquals(4000, userBalance(hotelService, 1));
        assertEquals(2, totalBookings(hotelService));
    }

    // -------------------- Assertion helpers --------------------

    private static void assertBookingFailsWithoutStateChange(
            HotelService svc,
            int userId, int room,
            LocalDate in, LocalDate out,
            int expectedBalanceAfter,
            int expectedBookingCountAfter
    ) {
        int beforeBookings = totalBookings(svc);
        int beforeBalance = userBalance(svc, userId);

        try {
            svc.bookRoom(userId, room, in, out);
        } catch (RuntimeException ignored) {

        }

        int afterBookings = totalBookings(svc);
        int afterBalance = userBalance(svc, userId);


        assertEquals(beforeBookings, afterBookings, "Booking count should not change on failure");
        assertEquals(beforeBalance, afterBalance, "User balance should not change on failure");


        assertEquals(expectedBookingCountAfter, afterBookings);
        assertEquals(expectedBalanceAfter, afterBalance);
    }

    private static void assertBookingSucceedsWithExpectedBalance(
            HotelService svc,
            int userId, int room,
            LocalDate in, LocalDate out,
            int expectedBalanceAfter,
            int expectedBookingCountAfter
    ) {
        int beforeBookings = totalBookings(svc);

        try {
            svc.bookRoom(userId, room, in, out);
        } catch (RuntimeException e) {
            fail("Expected booking to succeed, but it threw: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }

        int afterBookings = totalBookings(svc);
        int afterBalance = userBalance(svc, userId);

        assertEquals(beforeBookings + 1, afterBookings, "Booking count should increase by 1 on success");
        assertEquals(expectedBookingCountAfter, afterBookings, "Booking count should match expected scenario state");
        assertEquals(expectedBalanceAfter, afterBalance, "User balance should match expected scenario state");
    }

    // -------------------- helpers --------------------

    private static int userBalance(HotelService svc, int userId) {
        Object user = findEntityInServiceCollections(svc, "User", userId);
        return readInt(user, List.of("getBalance", "balance"), List.of("balance"));
    }

    private static int roomPricePerNight(HotelService svc, int roomNumber) {
        Object room = findEntityInServiceCollections(svc, "Room", roomNumber);
        // supports common names
        return readInt(
                room,
                List.of("getRoomPricePerNight", "getPricePerNight", "getPrice", "roomPricePerNight", "pricePerNight", "price"),
                List.of("roomPricePerNight", "pricePerNight", "price")
        );
    }

    private static int totalBookings(HotelService svc) {
        //  If HotelService stores bookings in a global list
        Integer direct = countCollectionElementsBySimpleName(svc, "Booking");
        if (direct != null) return direct;

        // Otherwise, count bookings inside each Room (common approach)
        Collection<?> rooms = findCollectionFieldLikely(svc, "Room", List.of("rooms", "roomList", "roomArray", "roomSet"));
        if (rooms == null) return 0;

        int total = 0;
        for (Object room : rooms) {
            total += countCollectionsInside(room, "Booking");
        }
        return total;
    }

    private static Object findEntityInServiceCollections(HotelService svc, String simpleName, int id) {
        Collection<?> coll = findCollectionFieldLikely(
                svc,
                simpleName,
                List.of(simpleName.toLowerCase() + "s", simpleName.toLowerCase() + "List", simpleName.toLowerCase() + "Set")
        );

        assertNotNull(coll, "Couldn't find collection of " + simpleName + " in HotelService");

        for (Object item : coll) {
            if (item == null) continue;
            if (!item.getClass().getSimpleName().equals(simpleName)) continue;

            int foundId = readInt(
                    item,
                    List.of("getId", "getUserId", "getRoomNumber", "id", "userId", "roomNumber"),
                    List.of("id", "userId", "roomNumber")
            );

            if (foundId == id) return item;
        }

        fail("Couldn't find " + simpleName + " with id=" + id);
        return null;
    }

    private static Collection<?> findCollectionFieldLikely(Object obj, String elementSimpleName, List<String> likelyNames) {
        // find a collection that already contains elements of desired type
        for (Field f : obj.getClass().getDeclaredFields()) {
            if (!Collection.class.isAssignableFrom(f.getType())) continue;
            f.setAccessible(true);
            try {
                Object v = f.get(obj);
                if (!(v instanceof Collection<?> c)) continue;

                for (Object e : c) {
                    if (e != null && e.getClass().getSimpleName().equals(elementSimpleName)) {
                        return c;
                    }
                }
            } catch (IllegalAccessException ignored) {}
        }

        // use field-name heuristics (works even if the collection is empty)
        for (Field f : obj.getClass().getDeclaredFields()) {
            if (!Collection.class.isAssignableFrom(f.getType())) continue;

            String name = f.getName().toLowerCase();
            boolean match = name.contains(elementSimpleName.toLowerCase());
            for (String likely : likelyNames) {
                match = match || name.equals(likely.toLowerCase()) || name.contains(likely.toLowerCase());
            }
            if (!match) continue;

            f.setAccessible(true);
            try {
                Object v = f.get(obj);
                if (v instanceof Collection<?> c) return c;
            } catch (IllegalAccessException ignored) {}
        }

        return null;
    }

    private static Integer countCollectionElementsBySimpleName(Object obj, String elementSimpleName) {
        for (Field f : obj.getClass().getDeclaredFields()) {
            if (!Collection.class.isAssignableFrom(f.getType())) continue;
            f.setAccessible(true);
            try {
                Object v = f.get(obj);
                if (!(v instanceof Collection<?> c)) continue;

                boolean anyTarget = false;
                for (Object e : c) {
                    if (e != null && e.getClass().getSimpleName().equals(elementSimpleName)) {
                        anyTarget = true;
                        break;
                    }
                }
                if (anyTarget) return c.size();
            } catch (IllegalAccessException ignored) {}
        }
        return null;
    }

    private static int countCollectionsInside(Object obj, String elementSimpleName) {
        int count = 0;
        for (Field f : obj.getClass().getDeclaredFields()) {
            if (!Collection.class.isAssignableFrom(f.getType())) continue;
            f.setAccessible(true);
            try {
                Object v = f.get(obj);
                if (!(v instanceof Collection<?> c)) continue;

                boolean isTargetList = false;
                for (Object e : c) {
                    if (e != null && e.getClass().getSimpleName().equals(elementSimpleName)) {
                        isTargetList = true;
                        break;
                    }
                }
                if (isTargetList) count += c.size();
            } catch (IllegalAccessException ignored) {}
        }
        return count;
    }

    private static int readInt(Object obj, List<String> methodNames, List<String> fieldNames) {
        for (String m : methodNames) {
            try {
                var method = obj.getClass().getMethod(m);
                Object val = method.invoke(obj);
                if (val instanceof Integer i) return i;
            } catch (Exception ignored) {}
        }
        // Try fields as fallback
        for (String fName : fieldNames) {
            try {
                Field f = obj.getClass().getDeclaredField(fName);
                f.setAccessible(true);
                Object val = f.get(obj);
                if (val instanceof Integer i) return i;
            } catch (Exception ignored) {}
        }
        throw new AssertionError("Could not read int from " + obj.getClass().getSimpleName());
    }
}