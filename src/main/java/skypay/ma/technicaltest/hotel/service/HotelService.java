package skypay.ma.technicaltest.hotel.service;

import org.springframework.stereotype.Service;
import skypay.ma.technicaltest.hotel.model.Booking;
import skypay.ma.technicaltest.hotel.model.Room;
import skypay.ma.technicaltest.hotel.model.RoomType;
import skypay.ma.technicaltest.hotel.model.User;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class HotelService {

    private final List<Room> rooms = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private final List<Booking>  bookings = new ArrayList<>();

    // ---------------------------------------------------------
    // 1. SET ROOM (Upsert Logic)
    // ---------------------------------------------------------
    public void setRoom(int roomNumber, RoomType roomType, int roomPricePerNight) {
        Room existingRoom = findRoom(roomNumber);

        if (existingRoom != null) {
            existingRoom.setType(roomType);
            existingRoom.setPricePerNight(roomPricePerNight);
        } else {
            rooms.add(new Room(roomNumber, roomType, roomPricePerNight));
        }
    }

    // ---------------------------------------------------------
    // 2. SET USER (Upsert Logic)
    // ---------------------------------------------------------
    public void setUser(int userId, int balance) {
        User existingUser = findUser(userId);
        if (existingUser != null) {
            existingUser.setBalance(balance);
        } else {
            users.add(new User(userId, balance));
        }
    }

    // ---------------------------------------------------------
    // 3. BOOK ROOM
    // ---------------------------------------------------------
    public void bookRoom(int userId, int roomNumber, LocalDate checkIn, LocalDate checkOut) {
        try {
            // Validate Dates
            if (checkOut.isBefore(checkIn) || checkOut.isEqual(checkIn)) {
                throw new IllegalArgumentException("Invalid date range: Check-out must be after check-in.");
            }

            // Find Entities
            User user = findUser(userId);
            Room room = findRoom(roomNumber);

            if (user == null) throw new IllegalArgumentException("User not found: " + userId);
            if (room == null) throw new IllegalArgumentException("Room not found: " + roomNumber);

            // Check Availability
            for (Booking b : bookings) {
                if (b.getRoomNumber() == roomNumber) {
                    boolean overlap = checkIn.isBefore(b.getCheckOut()) && checkOut.isAfter(b.getCheckIn());
                    if (overlap) {
                        throw new IllegalStateException("Room " + roomNumber + " is already booked for this period.");
                    }
                }
            }

            // Calculate Cost & Check Balance
            long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
            int totalCost = (int) (nights * room.getPricePerNight());

            if (user.getBalance() < totalCost) {
                throw new IllegalStateException("Insufficient balance. Cost: " + totalCost + ", Balance: " + user.getBalance());
            }

            // Execute Booking
            user.setBalance(user.getBalance() - totalCost);

            // Create booking with SNAPSHOT of room data
            Booking newBooking = new Booking(user, room, checkIn, checkOut, totalCost);
            bookings.add(newBooking);

            System.out.println("Success: User " + userId + " booked Room " + roomNumber + " for " + totalCost);

        } catch (Exception e) {
            System.out.println("Booking Failed: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------
    // 4. PRINTING
    // ---------------------------------------------------------
    public void printAll() {
        System.out.println("\n--- All Rooms (Latest to Oldest) ---");
        List<Room> reversedRooms = new ArrayList<>(rooms);
        Collections.reverse(reversedRooms);
        for (Room r : reversedRooms) System.out.println(r);

        System.out.println("\n--- All Bookings (Latest to Oldest) ---");
        List<Booking> reversedBookings = new ArrayList<>(bookings);
        Collections.reverse(reversedBookings);
        for (Booking b : reversedBookings) System.out.println(b);
    }

    public void printAllUsers() {
        System.out.println("\n--- All Users (Latest to Oldest) ---");
        List<User> reversedUsers = new ArrayList<>(users);
        Collections.reverse(reversedUsers);
        for (User u : reversedUsers) System.out.println(u);
    }

    // Helpers
    private Room findRoom(int roomNumber) {
        for (Room r : rooms) {
            if (r.getRoomNumber() == roomNumber) return r;
        }
        return null;
    }

    private User findUser(int userId) {
        for (User u : users) {
            if (u.getId() == userId) return u;
        }
        return null;
    }
}