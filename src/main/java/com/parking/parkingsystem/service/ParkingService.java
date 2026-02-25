package com.parking.parkingsystem.service;

import com.parking.parkingsystem.ParkingSlot;
import com.parking.parkingsystem.ParkingSlotRepository;
import com.parking.parkingsystem.ParkingHistory;
import com.parking.parkingsystem.ParkingHistoryRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.List;

@Service
public class ParkingService {

    private static final double RATE_PER_HOUR = 20.0; // ₹20 per hour
    private final ParkingSlotRepository repository;
    private final ParkingHistoryRepository historyRepository;

    public ParkingService(ParkingSlotRepository repository, ParkingHistoryRepository historyRepository) {
        this.repository = repository;
        this.historyRepository = historyRepository;
    }

    /**
     * Allocate a parking slot to a car
     * @param slotId - Slot ID to allocate
     * @param carNumber - Car number to store
     * @return Updated ParkingSlot
     * @throws IllegalArgumentException if slot is already occupied or invalid
     */
    public ParkingSlot allocateSlot(Long slotId, String carNumber) {
        // Validation: Check if slot exists
        ParkingSlot slot = repository.findById(slotId)
            .orElseThrow(() -> new IllegalArgumentException("❌ Slot not found!"));

        // Validation: Check if already occupied
        if (slot.isOccupied()) {
            throw new IllegalArgumentException("❌ Slot already occupied! Cannot allocate.");
        }

        // Validation: Check car number format
        if (carNumber == null || carNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("❌ Car number cannot be empty!");
        }

        // Allocate the slot
        slot.setOccupied(true);
        slot.setCarNumber(carNumber.trim());
        slot.setEntryTime(LocalDateTime.now());
        slot.setExitTime(null);
        slot.setTotalAmount(null);

        return repository.save(slot);
    }

    /**
     * Free a parking slot and calculate billing
     * @param slotId - Slot ID to free
     * @return Updated ParkingSlot with billing information
     * @throws IllegalArgumentException if slot is not occupied or invalid
     */
    public ParkingSlot freeSlot(Long slotId) {
        // Validation: Check if slot exists
        ParkingSlot slot = repository.findById(slotId)
            .orElseThrow(() -> new IllegalArgumentException("❌ Slot not found!"));

        // Validation: Check if slot is already free
        if (!slot.isOccupied()) {
            throw new IllegalArgumentException("❌ Slot is already free! Nothing to free.");
        }

        // Calculate parking duration and amount
        LocalDateTime exitTime = LocalDateTime.now();
        slot.setExitTime(exitTime);

        double amount = calculateBill(slot.getEntryTime(), exitTime);
        slot.setTotalAmount(amount);

        // Save to parking history before clearing the slot
        ParkingHistory history = new ParkingHistory();
        history.setSlotNumber(slot.getSlotNumber());
        history.setCarNumber(slot.getCarNumber());
        history.setEntryTime(slot.getEntryTime());
        history.setExitTime(exitTime);
        history.setAmount(amount);
        historyRepository.save(history);

        // Free the slot
        slot.setOccupied(false);
        slot.setCarNumber(null);
        slot.setEntryTime(null);
        slot.setExitTime(null);

        return repository.save(slot);
    }

    /**
     * Calculate parking bill based on hours parked
     * @param entryTime - Entry time
     * @param exitTime - Exit time
     * @return Amount to be paid (rounded to 2 decimals)
     */
    private double calculateBill(LocalDateTime entryTime, LocalDateTime exitTime) {
        Duration duration = Duration.between(entryTime, exitTime);
        long minParked = duration.toMinutes();

        // Minimum charge for 30 minutes
        if (minParked < 30) {
            return 10.0; // ₹10 minimum
        }

        // Calculate based on hours (rounded up)
        long hours = (minParked + 59) / 60; // Ceiling division
        double amount = hours * RATE_PER_HOUR;

        return Math.round(amount * 100.0) / 100.0; // Round to 2 decimals
    }

    /**
     * Get parking duration in human-readable format
     * @param slot - ParkingSlot
     * @return String representation of parking duration
     */
    public String getParkingDuration(ParkingSlot slot) {
        if (slot.getEntryTime() == null) {
            return "N/A";
        }

        LocalDateTime exitTime = slot.getExitTime() != null ? slot.getExitTime() : LocalDateTime.now();
        Duration duration = Duration.between(slot.getEntryTime(), exitTime);

        long hours = duration.toHours();
        long minutes = duration.toMinutes() % 60;

        if (hours == 0) {
            return minutes + " min";
        }
        return hours + "h " + minutes + "m";
    }

    /**
     * Get all parking slots
     * @return List of all parking slots
     */
    public List<ParkingSlot> getAllSlots() {
        return repository.findAll();
    }

    /**
     * Get occupied slots count
     * @return Count of occupied slots
     */
    public long getOccupiedCount() {
        return repository.findAll().stream()
            .filter(ParkingSlot::isOccupied)
            .count();
    }

    /**
     * Get free slots count
     * @return Count of free slots
     */
    public long getFreeCount() {
        long total = repository.findAll().size();
        return total - getOccupiedCount();
    }
}
