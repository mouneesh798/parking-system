package com.parking.parkingsystem;

import com.parking.parkingsystem.service.ParkingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/parking")
public class ParkingController {

    private final ParkingSlotRepository repository;
    private final ParkingService parkingService;
    private final ParkingHistoryRepository historyRepository;

    public ParkingController(ParkingSlotRepository repository, ParkingService parkingService, ParkingHistoryRepository historyRepository) {
        this.repository = repository;
        this.parkingService = parkingService;
        this.historyRepository = historyRepository;
    }

    @PostMapping("/add")
    public ResponseEntity<?> addSlot(@RequestBody ParkingSlot slot) {
        try {
            if (slot.getSlotNumber() == null || slot.getSlotNumber().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "❌ Slot number cannot be empty!"));
            }
            slot.setOccupied(false);
            return ResponseEntity.ok(repository.save(slot));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "❌ Error creating slot: " + e.getMessage()));
        }
    }

    @GetMapping("/all")
    public ResponseEntity<List<ParkingSlot>> getAllSlots() {
        try {
            List<ParkingSlot> slots = parkingService.getAllSlots();
            return ResponseEntity.ok(slots);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        try {
            List<ParkingSlot> allSlots = parkingService.getAllSlots();
            long occupiedSlots = parkingService.getOccupiedCount();
            long totalSlots = allSlots.size();
            long freeSlots = parkingService.getFreeCount();

            return ResponseEntity.ok(Map.of(
                "totalSlots", totalSlots,
                "occupiedSlots", occupiedSlots,
                "freeSlots", freeSlots
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/allocate/{id}")
    public ResponseEntity<?> allocateSlot(
            @PathVariable Long id,
            @RequestBody AllocateRequest request) {
        try {
            ParkingSlot slot = parkingService.allocateSlot(id, request.carNumber);
            return ResponseEntity.ok(slot);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "❌ Error allocating slot: " + e.getMessage()));
        }
    }

    @PutMapping("/free/{id}")
    public ResponseEntity<?> freeSlot(@PathVariable Long id) {
        try {
            ParkingSlot slot = parkingService.freeSlot(id);
            return ResponseEntity.ok(Map.of(
                "message", "✅ Slot freed successfully!",
                "slot", slot,
                "amount", "₹" + slot.getTotalAmount()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "❌ Error freeing slot: " + e.getMessage()));
        }
    }

    @GetMapping("/duration/{id}")
    public ResponseEntity<?> getParkingDuration(@PathVariable Long id) {
        try {
            ParkingSlot slot = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("❌ Slot not found!"));
            
            String duration = parkingService.getParkingDuration(slot);
            return ResponseEntity.ok(Map.of("duration", duration));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/history")
    public ResponseEntity<List<ParkingHistory>> getHistory() {
        try {
            List<ParkingHistory> history = historyRepository.findAll();
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/history/{carNumber}")
    public ResponseEntity<List<ParkingHistory>> searchByCarNumber(@PathVariable String carNumber) {
        try {
            List<ParkingHistory> history = historyRepository.findByCarNumber(carNumber);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Inner class for request body
    public static class AllocateRequest {
        public String carNumber;
    }
}

