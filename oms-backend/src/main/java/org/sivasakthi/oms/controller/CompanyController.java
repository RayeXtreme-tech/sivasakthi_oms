package org.sivasakthi.oms.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sivasakthi.oms.dto.*;
import org.sivasakthi.oms.service.AgentPDFService;
import org.sivasakthi.oms.service.CompanyService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/companies")
@Slf4j
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;
    private final AgentPDFService agentPDFService;

    @PostMapping
    public ResponseEntity<CompanyDto> createCompany(@RequestParam String name) {
        log.info("CompanyController:createCompany endpoint started with payload: {}", name);
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.createCompany(name));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompanyDto> updateCompany(@PathVariable long id, @RequestParam String name) {
        log.info("CompanyController:updateCompany endpoint started with payload: {}", name);
        return ResponseEntity.ok(companyService.updateCompany(id, name));
    }

    @GetMapping
    public ResponseEntity<List<CompanyDto>> getCompanies() {
        log.info("CompanyController:getCompanies endpoint started");
        return ResponseEntity.ok(companyService.getCompanies());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompanyDto> getCompanyById(@PathVariable long id) {
        log.info("CompanyController:getCompanyById endpoint started");
        return ResponseEntity.ok(companyService.getCompanyDetails(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCompanyById(@PathVariable long id) {
        log.info("CompanyController:deleteCompanyById endpoint started with id: {}", id);
        return ResponseEntity.ok(companyService.deleteCompanyById(id));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionDto>> getTransactions(@PathVariable long id) {
        log.info("CompanyController:getTransactions endpoint started with id: {}", id);
        return ResponseEntity.ok(companyService.getTransactions(id));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<byte[]> downloadBalance(@PathVariable long id) {
        log.info("CompanyController:downloadBalance endpoint started with id: {}", id);
        byte[] pdfBytes = agentPDFService.generateBalanceSheet(id, false);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("balance_", id +".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadCompany(@PathVariable long id) {
        log.info("CompanyController:downloadCompany endpoint started with id: {}", id);
        byte[] pdfBytes = agentPDFService.generateAllPurchasePDF(id, false);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("company_", id +".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    @GetMapping("/{id}/analytics")
    public ResponseEntity<AgentAnalyticsDto> getAnalyticsData(@PathVariable long id) {
        log.info("CompanyController:getAnalyticsData endpoint started with id: {}", id);
        return ResponseEntity.ok(companyService.getAnalyticsData(id));
    }

    //purchase related controllers
    @GetMapping("/{id}/purchases")
    public ResponseEntity<PurchasesDto> getPurchases(@PathVariable long id) {
        log.info("CompanyController:getPurchases endpoint started with id: {}", id);
        return ResponseEntity.ok(companyService.getPurchases(id));
    }

    @PostMapping("/{id}/purchases")
    public ResponseEntity<PurchaseDto> createPurchase(@PathVariable long id,
                                                      @RequestBody PurchaseDto purchaseDto) {
        log.info("CompanyController:createPurchase endpoint started with payload: {}", purchaseDto);
        return ResponseEntity.ok(companyService.createPurchase(id, purchaseDto));
    }

    @GetMapping("/{id}/purchases/{purchaseId}")
    public ResponseEntity<PurchaseDto> getPurchaseById(@PathVariable long purchaseId) {
        log.info("CompanyController:getPurchaseById endpoint started with id: {}", purchaseId);
        return ResponseEntity.ok(companyService.getPurchaseById(purchaseId));
    }

    @PutMapping("/{id}/purchases")
    public ResponseEntity<PurchaseDto> updatePurchase(@RequestBody PurchaseDto purchaseDto) {
        log.info("CompanyController:updatePurchase endpoint started with payload: {}", purchaseDto);
        return ResponseEntity.ok(companyService.updatePurchase(purchaseDto));
    }

    @DeleteMapping("/{id}/purchases/{purchaseId}")
    public ResponseEntity<String> deletePurchase(@PathVariable long purchaseId) {
        log.info("CompanyController:deletePurchase endpoint started with id: {}", purchaseId);
        return ResponseEntity.ok(companyService.deletePurchase(purchaseId));
    }

    @GetMapping("/{id}/purchases/{purchaseId}/download")
    public ResponseEntity<byte[]> downloadPurchase(@PathVariable long purchaseId) {
        log.info("CompanyController:downloadPurchase endpoint started with id: {}", purchaseId);
        byte[] pdfBytes = agentPDFService.generatePurchasePDF(purchaseId, false);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("purchase_", purchaseId +".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    //payment related controllers
    @GetMapping("/{id}/payments")
    public ResponseEntity<PaymentsDto> getPayments(@PathVariable long id) {
        log.info("CompanyController:getPayments endpoint started with id: {}", id);
        return ResponseEntity.ok(companyService.getPayments(id));
    }

    @PostMapping("/{id}/payments")
    public ResponseEntity<PaymentDto> createPayment(@PathVariable long id,
                                                    @RequestBody PaymentDto paymentDto) {
        log.info("CompanyController:createPayment endpoint started with payload: {}", paymentDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.createPayment(id, paymentDto));
    }

    @PutMapping("/{id}/payments")
    public ResponseEntity<PaymentDto> updatePayment(@RequestBody PaymentDto paymentDto) {
        log.info("CompanyController:updatePayment endpoint started with payload: {}", paymentDto);
        return ResponseEntity.ok(companyService.updatePayment(paymentDto));
    }

    @DeleteMapping("/{id}/payments/{paymentId}")
    public ResponseEntity<String> deletePayment(@PathVariable long paymentId) {
        log.info("CompanyController:deletePayment endpoint started with id: {}", paymentId);
        return ResponseEntity.ok(companyService.deletePayment(paymentId));
    }
}
