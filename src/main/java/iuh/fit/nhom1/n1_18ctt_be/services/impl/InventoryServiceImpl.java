package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.ImportSlip;
import iuh.fit.nhom1.n1_18ctt_be.repository.ImportSlipRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final ImportSlipRepository importSlipRepository;

    @Override
    public List<ImportSlip> findAllImportSlips() {
        return importSlipRepository.findAll();
    }
}