package skypay.ma.technicaltest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import skypay.ma.technicaltest.common.DateService;
import skypay.ma.technicaltest.hotel.model.RoomType;
import skypay.ma.technicaltest.hotel.service.HotelService;

import java.time.LocalDate;

@SpringBootApplication
public class SkypayTestApplication {

    public static void main(String[] args) {
        SpringApplication.run(SkypayTestApplication.class, args);
    }

}
