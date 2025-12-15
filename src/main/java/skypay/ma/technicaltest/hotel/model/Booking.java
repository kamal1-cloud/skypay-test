package skypay.ma.technicaltest.hotel.model;

import java.time.LocalDate;

public class Booking {
    private final User user;
    private final int roomNumber;

    private final int priceSnapshot;
    private final RoomType roomTypeSnapshot;

    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final int totalCost;

    public Booking(User user, Room room, LocalDate checkIn, LocalDate checkOut, int totalCost) {
        this.user = user;
        this.roomNumber = room.getRoomNumber();
        this.priceSnapshot = room.getPricePerNight();
        this.roomTypeSnapshot = room.getType();

        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.totalCost = totalCost;
    }

    public int getRoomNumber() { return roomNumber; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }

    @Override
    public String toString() {
        return String.format("Booking: User %d | Room %d (%s) | %s to %s | Cost: %d (at %d/night)",
                user.getId(), roomNumber, roomTypeSnapshot, checkIn, checkOut, totalCost, priceSnapshot);
    }
}
