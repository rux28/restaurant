package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.ReservationDto;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ReservationMapper {
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    // `now` is the restaurant's local time, used to tell upcoming bookings from past ones
    public static ReservationDto mapReservationToDto(Reservation reservation, LocalDateTime now) {
        return ReservationDto.builder()
                .id(reservation.getId())
                .date(reservation.getStartTime().toLocalDate())
                .time(reservation.getStartTime().format(TIME_FORMAT))
                .endTime(reservation.getEndTime().format(TIME_FORMAT))
                .partySize(reservation.getPartySize())
                .tableNumber(reservation.getTable().getNumber())
                .tableArea(reservation.getTable().getArea())
                .status(reservation.getStatus())
                .notes(reservation.getNotes())
                .guestName(TableMapper.displayName(reservation.getUser()))
                .guestEmail(reservation.getUser().getEmail())
                .guestPhone(reservation.getUser().getPhoneNumber())
                .upcoming(reservation.getStatus() == ReservationStatus.CONFIRMED
                        && reservation.getStartTime().isAfter(now))
                .createdAt(reservation.getCreatedAt())
                .build();
    }
}
