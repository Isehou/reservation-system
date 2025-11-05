package springcourse.reservationsystem;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ReservationService {

    private final Map<Long, Reservation> reservationMap;
    private final AtomicLong idCounter; // long for многопоточность


    private final ReservationRepository reservationRepository;

    public ReservationService(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
        idCounter = new AtomicLong();
        reservationMap = new HashMap<>();

    }

    public List<Reservation> findAllReservation() {
        List<ReservationEntity> allEntities = reservationRepository.findAll();


        return reservationMap.values().stream().toList();
    }


    public Reservation  getReservationById(Long id) {
        if(!reservationMap.containsKey(id)) {
            throw new NoSuchElementException("Not found reservation with id " + id);
        }
        return reservationMap.get(id);
    }

    public Reservation createReservation(Reservation reservationToCreate) {
        if(reservationToCreate.id() != null) {
            throw new IllegalArgumentException("ID should be null");
        }
        if(reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be null");
        }
        var newReservation = new Reservation(
                idCounter.incrementAndGet(),
                reservationToCreate.userId(),
                reservationToCreate.roomId(),
                reservationToCreate.startDate(),
                reservationToCreate.endDate(),
                ReservationStatus.PENDING
        );
        reservationMap.put(newReservation.id(), newReservation);
        return newReservation;
    }

    public Reservation updateReservation(Long id, Reservation reservationToUpdate) {
         if(!reservationMap.containsKey(id)) {
             throw new NoSuchElementException("Not found reservation with id " + id);
         }
         var reservation = reservationMap.get(id);
         if(reservation.status() != ReservationStatus.PENDING) {
             throw new IllegalArgumentException("Cannot modify reservation status=" + reservation.status());
         }

        var updatedReservation = new Reservation(
                reservation.id(),
                reservationToUpdate.userId(),
                reservationToUpdate.roomId(),
                reservationToUpdate.startDate(),
                reservationToUpdate.endDate(),
                ReservationStatus.PENDING
        );
         reservationMap.put(reservation.id(), updatedReservation);
         return updatedReservation;
    }

    public void deleteReservation(Long id) {
        if(!reservationMap.containsKey(id)) {
            throw new NoSuchElementException("Not found reservation with id " + id);
        }
        reservationMap.remove(id);
    }

    public Reservation approveReservation(Long id) {
        if(!reservationMap.containsKey(id)) {
            throw new NoSuchElementException("Not found reservation with id " + id);
        }
        var reservation = reservationMap.get(id);

        if(reservation.status() != ReservationStatus.PENDING) {
            throw new IllegalArgumentException("Cannot approve reservation status=" + reservation.status());
        }
        var isConflict = isReservationConflict(reservation);

        if(isConflict) {
            throw new IllegalArgumentException("Cannot approve because of conflict" + reservation.status());
        }

        var approvedReservation = new Reservation(
                reservation.id(),
                reservation.userId(),
                reservation.roomId(),
                reservation.startDate(),
                reservation.endDate(),
                ReservationStatus.APPROVED
        );
        reservationMap.put(reservation.id(), approvedReservation);
        return approvedReservation;
    }

    private boolean isReservationConflict(Reservation reservation) {
        for(Reservation existingReservation: reservationMap.values()) {
            if(reservation.id().equals(existingReservation.id())) {
                continue;
            }
            if(reservation.roomId().equals(existingReservation.roomId())) {
                continue;
            }
            if(!existingReservation.status().equals(ReservationStatus.APPROVED)) {
                continue;
            }
            if(reservation.startDate().isBefore(existingReservation.endDate())
                && existingReservation.startDate().isBefore(reservation.endDate())) {
                return true;
            }

        }
        return false;
    }
}
