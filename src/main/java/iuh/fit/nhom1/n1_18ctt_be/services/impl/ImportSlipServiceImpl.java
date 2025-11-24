package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.ImportSlip;
import iuh.fit.nhom1.n1_18ctt_be.repository.ImportSlipRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.ImportSlipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ImportSlipServiceImpl implements ImportSlipService {

    private final ImportSlipRepository importSlipRepository;

    @Override
    public List<ImportSlip> findAllImportSlips() {
        return importSlipRepository.findAllWithRelations();
    }
}

