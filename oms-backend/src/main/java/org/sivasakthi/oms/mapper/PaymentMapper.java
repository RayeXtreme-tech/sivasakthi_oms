package org.sivasakthi.oms.mapper;

import org.sivasakthi.oms.dto.PaymentDto;
import org.sivasakthi.oms.entity.CompanyPayment;

public class PaymentMapper {

    public static PaymentDto toDto(Object paymentObj) {
        PaymentDto paymentDto = new PaymentDto();

        if(paymentObj instanceof CompanyPayment payment) {
            paymentDto.setId(payment.getId());
            paymentDto.setDate(payment.getDate());
            paymentDto.setMode(payment.getMode().label);
            paymentDto.setAmount(payment.getAmount());
            paymentDto.setDescription(payment.getDescription());
        }

        return paymentDto;
    }
}
