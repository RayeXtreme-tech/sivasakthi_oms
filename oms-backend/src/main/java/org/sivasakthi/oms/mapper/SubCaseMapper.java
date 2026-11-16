package org.sivasakthi.oms.mapper;

import lombok.RequiredArgsConstructor;
import org.sivasakthi.oms.dto.CaseDto;
import org.sivasakthi.oms.dto.CompanyProductDto;
import org.sivasakthi.oms.dto.SubCaseDto;
import org.sivasakthi.oms.entity.CompanyCase;
import org.sivasakthi.oms.entity.CompanySubCase;
import org.sivasakthi.oms.entity.CompanySubCaseItem;
import org.sivasakthi.oms.repository.CompanySubCaseItemRepo;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class SubCaseMapper {

    public static SubCaseDto toDto(Object subCaseObj, Object itemRepoObj) {
        SubCaseDto subCaseDto = new SubCaseDto();
        if(subCaseObj instanceof CompanySubCase companySubCase &&
                itemRepoObj instanceof CompanySubCaseItemRepo itemRepo) {
            List<CompanySubCaseItem> subCaseItems = itemRepo.findBySubCase(companySubCase);
            Map<CompanyProductDto, Double> items = new HashMap<>();
            subCaseItems.forEach(item -> {
                CompanyProductDto product = CostPriceMapper.toDto(item.getCostPrice());
                items.put(product, item.getQuantity());
            });
            subCaseDto.setId(companySubCase.getId());
            subCaseDto.setItems(items);
        }
        return subCaseDto;
    }
}
