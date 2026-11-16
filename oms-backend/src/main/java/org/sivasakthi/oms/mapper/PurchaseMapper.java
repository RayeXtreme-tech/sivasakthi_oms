package org.sivasakthi.oms.mapper;

import org.sivasakthi.oms.dto.CaseDto;
import org.sivasakthi.oms.dto.PurchaseDto;
import org.sivasakthi.oms.dto.SubCaseDto;
import org.sivasakthi.oms.entity.CompanyPurchase;

import java.util.List;

public class PurchaseMapper {

    public static PurchaseDto toDto(Object purchaseObj, List<CaseDto> cases, List<SubCaseDto> subCases) {
        PurchaseDto purchaseDto = new PurchaseDto();

        if(purchaseObj instanceof CompanyPurchase purchase) {
            purchaseDto.setId(purchase.getId());
            purchaseDto.setDate(purchase.getDate());
            purchaseDto.setNoOfCases(purchase.getNoOfCases());
            purchaseDto.setDescription(purchase.getDescription());
            purchaseDto.setStatus(purchase.getStatus().label);
            purchaseDto.setLabourCharge(purchase.getLabourCharge());
            purchaseDto.setTransportCharge(purchase.getTransportCharge());
            purchaseDto.setTransportChargeLocal(purchase.getTransportChargeLocal());
            purchaseDto.setCases(cases);
            purchaseDto.setSubCases(subCases);
        }


        return  purchaseDto;
    }
}
