package com.parking.parkingsystem;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/parking")
public class ParkingController {

    private final ParkingSlotRepository repository;

    public ParkingController(ParkingSlotRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/add")
    public ParkingSlot addSlot(@RequestBody ParkingSlot slot) {
        return repository.save(slot);
    }

    @GetMapping("/all")
    public List<ParkingSlot> getAllSlots() {
        return repository.findAll();
    }
}

