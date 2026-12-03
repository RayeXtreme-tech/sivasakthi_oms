package org.sivasakthi.oms.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.sivasakthi.oms.dto.*;
import org.sivasakthi.oms.entity.*;
import org.sivasakthi.oms.enums.PurchaseStatus;
import org.sivasakthi.oms.enums.TransactionMode;
import org.sivasakthi.oms.exception.SSProgrammingException;
import org.sivasakthi.oms.exception.SSResourceException;
import org.sivasakthi.oms.mapper.*;
import org.sivasakthi.oms.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.time.Month.*;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepo companyRepo;
    private final CompanyAgentRepo companyAgentRepo;
    private final AgentProductService agentProductService;
    private final CompanyPurchaseRepo companyPurchaseRepo;
    private final CompanyCaseRepo caseRepo;
    private final CompanySubCaseRepo subCaseRepo;
    private final CompanySubCaseItemRepo subCaseItemRepo;
    private final CompanyPaymentRepo companyPaymentRepo;
    private final CostPriceRepo costPriceRepo;

    // Company
    @Transactional
    public CompanyDto createCompany(String name) {
        validateName(name);
        Company company = new Company();
        company.setName(name.trim());
        Company createdCompany = companyRepo.save(company);

        CompanyAgent companyAgent = new CompanyAgent();
        companyAgent.setCompany(createdCompany);
        companyAgentRepo.save(companyAgent);
        return CompanyMapper.toDto(createdCompany);
    }

    @Transactional
    public CompanyDto updateCompany(long id, String name) {
        validateName(name);
        Company company = getCompanyById(id);
        company.setName(name.trim());
        return CompanyMapper.toDto(companyRepo.save(company));
    }

    public List<CompanyDto> getCompanies() {
        return companyRepo.findAll()
                .stream()
                .filter(company -> companyAgentRepo.findByCompanyAndAgent(company, null).isPresent())
                .sorted(Comparator.comparing(Company::getId).reversed())
                .map(this::addAdditionalInfo)
                .toList();
    }

    @Transactional
    public String deleteCompanyById(long id) {
        Company company = getCompanyById(id);
        List<CompanyAgent> companyAgents = companyAgentRepo.findByCompany(company);

        if(companyAgents.size() > 1) {
            throw new SSProgrammingException("Company is associated with multiple agents");
        }

        companyAgentRepo.delete(companyAgents.getFirst());
        companyRepo.delete(company);
        return "Company with Id - " + id + " has been deleted successfully";
    }

    public Company getCompanyById(long id) {
        return companyRepo.findById(id)
                .orElseThrow(() -> new SSResourceException("Unknown Company Id : " + id));
    }

    public CompanyDto getCompanyDetails(long id) {
        Company company = getCompanyById(id);
        CompanyAgent agent = companyAgentRepo.findByCompanyAndAgent(company, null)
                .orElseThrow(() -> new SSResourceException("Unable to get agent info"));

        CompanyDto companyDto = CompanyMapper.toDto(company);
        companyDto.setAgentId(agent.getId());
        return companyDto;
    }

    public List<TransactionDto> getTransactions(long id) {
        List<TransactionDto> transactions = new ArrayList<>();
        List<PurchaseRowDto> purchases = getPurchases(id).getPurchases();
        List<PaymentDto> payments = getPayments(id).getPayments();

        Map<LocalDate, List<Object>> transactionsByDate = Stream.concat(
                        purchases.stream().map(p -> (Object) p),
                        payments.stream().map(p -> (Object) p)
                )
                .collect(Collectors.groupingBy(
                        t -> {
                            if (t instanceof PurchaseRowDto) return ((PurchaseRowDto) t).getDate();
                            return ((PaymentDto) t).getDate();
                        }
                ));

        for(Map.Entry<LocalDate, List<Object>> entry: transactionsByDate.entrySet()) {
            TransactionDto transaction = new TransactionDto();
            transaction.setDate(entry.getKey());

            Map<Boolean, List<Object>> partitionObjects = entry.getValue().stream()
                    .collect(Collectors.partitioningBy(o -> o instanceof PurchaseRowDto));

            List<Object> sortedPurchases = partitionObjects.get(true);
            List<Double> purchaseList = new ArrayList<>();
            double totalPurchases = 0;
            for(Object purchase : sortedPurchases) {
                purchaseList.add(((PurchaseRowDto)purchase).getAmount());
                totalPurchases = totalPurchases + ((PurchaseRowDto)purchase).getAmount();
            }
            transaction.setPurchases(purchaseList);
            transaction.setTotalPurchases(totalPurchases);

            List<Object> sortedPayments = partitionObjects.get(false);
            List<Double> paymentList = new ArrayList<>();
            double totalPayments = 0;
            for(Object payment : sortedPayments) {
                paymentList.add(((PaymentDto)payment).getAmount());
                totalPayments = totalPayments + ((PaymentDto)payment).getAmount();
            }
            transaction.setPayments(paymentList);
            transaction.setTotalPayments(totalPayments);
            transactions.add(transaction);
        }
        AtomicReference<Double> balance = new AtomicReference<>((double) 0);
        return transactions.stream()
                .sorted(Comparator.comparing(TransactionDto::getDate))
                .peek(transaction -> {
                    balance.set(balance.get() + transaction.getTotalPurchases() - transaction.getTotalPayments());
                    transaction.setBalance(balance.get());
                })
                .toList();
    }

    public AgentAnalyticsDto getAnalyticsData(long id) {
        AgentAnalyticsDto analyticsDto = new AgentAnalyticsDto();
        List<Month> months = List.of(
                DECEMBER, JANUARY, FEBRUARY, MARCH, APRIL, MAY,
                JUNE, JULY, AUGUST, SEPTEMBER, OCTOBER, NOVEMBER
        );
        Map<Month, Double> monthWisePurchases = getPurchases(id).getPurchases().stream()
                .collect(Collectors.groupingBy(
                        p -> p.getDate().getMonth(),
                        Collectors.summingDouble(PurchaseRowDto::getAmount)
                ));
        Map<Month, Double> monthWisePayments = getPayments(id).getPayments().stream()
                .collect(Collectors.groupingBy(
                        p -> p.getDate().getMonth(),
                        Collectors.summingDouble(PaymentDto::getAmount)
                ));

        //Purchase data - Month wise
        List<Double> purchaseMonthWise = new ArrayList<>();
        months.forEach(m -> {
            double amount = monthWisePurchases.get(m) == null ? 0 : monthWisePurchases.get(m);
            purchaseMonthWise.add(amount);
        });
        analyticsDto.setMonthWisePurchase(purchaseMonthWise);

        //Payment data - Month wise
        List<Double> paymentMonthWise = new ArrayList<>();
        months.forEach(m -> {
            double amount = monthWisePayments.get(m) == null ? 0 : monthWisePayments.get(m);
            paymentMonthWise.add(amount);
        });
        analyticsDto.setMonthWisePayment(paymentMonthWise);

        //Purchase data - trend
        List<Double> purchaseTrend = new ArrayList<>();
        double totalPurchases = 0;
        int index = months.indexOf(LocalDate.now().getMonth());
        for(int i=0; i<months.size(); i++) {
            if(i <= index) {
                double purchase = monthWisePurchases.get(months.get(i)) == null ? 0 : monthWisePurchases.get(months.get(i));
                totalPurchases = totalPurchases + purchase;
                purchaseTrend.add(totalPurchases);
            } else {
                purchaseTrend.add(null);
            }
        }
        analyticsDto.setTrendWisePurchase(purchaseTrend);

        //Payment data - trend
        List<Double> paymentTrend = new ArrayList<>();
        double totalPayments = 0;
        for(int i=0; i<months.size(); i++) {
            if(i <= index) {
                double payment = monthWisePayments.get(months.get(i)) == null ? 0 : monthWisePayments.get(months.get(i));
                totalPayments = totalPayments + payment;
                paymentTrend.add(totalPayments);
            } else {
                purchaseTrend.add(null);
            }
        }
        analyticsDto.setTrendWisePayment(paymentTrend);

        return analyticsDto;
    }

    //Company - Purchases
    public PurchasesDto getPurchases(long id) {
        PurchasesDto purchasesDto = new PurchasesDto();

        Company company = getCompanyById(id);
        List<CompanyPurchase> purchases = companyPurchaseRepo.findByCompany(company);

        List<PurchaseRowDto> purchaseRowDtos = new ArrayList<>();
        int totalCases = 0;
        double totalAmount = 0;
        for(CompanyPurchase purchase: purchases) {
            PurchaseRowDto purchaseRowDto = new PurchaseRowDto();

            double purchaseAmount = 0;

            List<CompanyCase> cases = caseRepo.findByPurchase(purchase);
            for(CompanyCase companyCase: cases) {
                purchaseAmount = purchaseAmount + getCaseAmount(companyCase);
            }
            List<CompanySubCase> subCases = subCaseRepo.findByPurchase(purchase);
            for(CompanySubCase subCase: subCases) {
                purchaseAmount = purchaseAmount + getSubCaseAmount(subCase);
            }

            purchaseRowDto.setId(purchase.getId());
            purchaseRowDto.setDate(purchase.getDate());
            purchaseRowDto.setNoOfCases(purchase.getNoOfCases());
            purchaseRowDto.setAmount(purchaseAmount);
            purchaseRowDto.setStatus(purchase.getStatus().label);
            purchaseRowDtos.add(purchaseRowDto);

            totalCases = totalCases + purchase.getNoOfCases();
            totalAmount = totalAmount + purchaseAmount;
        }

        purchasesDto.setTotalCases(totalCases);
        purchasesDto.setTotalAmount(totalAmount);
        purchasesDto.setPurchases(purchaseRowDtos.stream()
                .sorted(Comparator.comparing(PurchaseRowDto::getId).reversed())
                .toList());
        return purchasesDto;
    }

    public PurchaseDto getPurchaseById(long purchaseId) {
        CompanyPurchase purchase = companyPurchaseRepo.findById(purchaseId)
                .orElseThrow(() -> new SSResourceException("Unknown purchase id: " + purchaseId));

        List<CompanyCase> cases = caseRepo.findByPurchase(purchase);
        List<CaseDto> caseDtos = cases.stream().map(CaseMapper::toDto).toList();

        List<CompanySubCase> subCases = subCaseRepo.findByPurchase(purchase);
        List<SubCaseDto> subCaseDtos = subCases.stream()
                .map(subCase -> SubCaseMapper.toDto(subCase, subCaseItemRepo))
                .toList();

        return PurchaseMapper.toDto(purchase, caseDtos, subCaseDtos);
    }

    @Transactional
    public PurchaseDto createPurchase(long id, PurchaseDto purchaseDto) {
        validatePurchase(purchaseDto);
        Company company = getCompanyById(id);

        CompanyPurchase purchase = new CompanyPurchase();
        purchase.setCompany(company);
        purchase.setDate(purchaseDto.getDate());
        purchase.setStatus(PurchaseStatus.fromLabel(purchaseDto.getStatus()));
        purchase.setNoOfCases(purchaseDto.getNoOfCases());
        purchase.setDescription(purchaseDto.getDescription());
        purchase.setTransportCharge(purchaseDto.getTransportCharge());
        purchase.setTransportChargeLocal(purchaseDto.getTransportChargeLocal());
        purchase.setLabourCharge(purchaseDto.getLabourCharge());
        CompanyPurchase createdPurchase = companyPurchaseRepo.save(purchase);

        List<CaseDto> cases = purchaseDto.getCases();
        List<CaseDto> createdCases = new ArrayList<>();
        for(CaseDto caseDto: cases) {
            CostPrice costPrice = costPriceRepo.findById(caseDto.getProduct().getId())
                    .orElseThrow(() -> new SSResourceException("Unknown Product Id : " + caseDto.getId()));
            CompanyCase companyCase = new CompanyCase();
            companyCase.setPurchase(createdPurchase);
            companyCase.setCostPrice(costPrice);
            companyCase.setQuantity(caseDto.getQuantity());
            createdCases.add(CaseMapper.toDto(caseRepo.save(companyCase)));
        }

        List<SubCaseDto> subCases = purchaseDto.getSubCases();
        List<SubCaseDto> createdSubCases = new ArrayList<>();
        for(SubCaseDto subCaseDto: subCases) {
            CompanySubCase subCase = new CompanySubCase();
            subCase.setPurchase(createdPurchase);
            CompanySubCase createdSubCase = subCaseRepo.save(subCase);

            List<SubCaseItemDto> items = subCaseDto.getItems();
            items.forEach( itemDto -> {
                CompanySubCaseItem item = new CompanySubCaseItem();
                CostPrice costPrice = costPriceRepo.findById(itemDto.getProduct().getId())
                        .orElseThrow(() -> new SSResourceException("Unknown Product Id : " + itemDto.getProduct().getId()));
                item.setSubCase(createdSubCase);
                item.setCostPrice(costPrice);
                item.setQuantity(itemDto.getQuantity());
                subCaseItemRepo.save(item);
            });
            createdSubCases.add(SubCaseMapper.toDto(createdSubCase, subCaseItemRepo));
        }

        return PurchaseMapper.toDto(createdPurchase, createdCases, createdSubCases);
    }

    @Transactional
    public PurchaseDto updatePurchase(PurchaseDto purchaseDto) {
        validatePurchase(purchaseDto);
        CompanyPurchase purchase = companyPurchaseRepo.findById(purchaseDto.getId())
                .orElseThrow(() -> new SSResourceException("Unknown Purchase Id : " + purchaseDto.getId()));

        //Save updated purchase obj
        purchase.setDate(purchaseDto.getDate());
        purchase.setStatus(PurchaseStatus.fromLabel(purchaseDto.getStatus()));
        purchase.setNoOfCases(purchaseDto.getNoOfCases());
        purchase.setDescription(purchaseDto.getDescription());
        purchase.setTransportCharge(purchaseDto.getTransportCharge());
        purchase.setTransportChargeLocal(purchaseDto.getTransportChargeLocal());
        purchase.setLabourCharge(purchaseDto.getLabourCharge());
        CompanyPurchase updatedPurchase = companyPurchaseRepo.save(purchase);

        //Update cases info
        List<CaseDto> caseDtos = purchaseDto.getCases();
        List<CompanyCase> cases = caseRepo.findByPurchase(updatedPurchase);
        updateCaseInfo(updatedPurchase, caseDtos, cases);

        //Update sub-case info
        List<SubCaseDto> subCaseDtos = purchaseDto.getSubCases();
        List<CompanySubCase> subCases = subCaseRepo.findByPurchase(updatedPurchase);
        updateSubCaseInfo(updatedPurchase, subCaseDtos, subCases);

        return getPurchaseById(updatedPurchase.getId());
    }

    @Transactional
    public String deletePurchase(long purchaseId) {
        CompanyPurchase purchase = companyPurchaseRepo.findById(purchaseId)
                .orElseThrow(() -> new SSResourceException("Unknown Purchase Id : " + purchaseId));
        List<CompanyCase> cases = caseRepo.findByPurchase(purchase);
        List<CompanySubCase> subCases = subCaseRepo.findByPurchase(purchase);
        List<CompanySubCaseItem> subCaseItems = new ArrayList<>();
        subCases.forEach(subCase -> {
            List<CompanySubCaseItem> items = subCaseItemRepo.findBySubCase(subCase);
            subCaseItems.addAll(items);
        });

        subCaseItemRepo.deleteAll(subCaseItems);
        subCaseRepo.deleteAll(subCases);
        caseRepo.deleteAll(cases);
        companyPurchaseRepo.delete(purchase);
        return "Purchase with Id : " + purchaseId + " has been deleted successfully";
    }


    //Company - Payments
    public PaymentsDto getPayments(long id) {
        PaymentsDto paymentsDto = new PaymentsDto();

        Company company = getCompanyById(id);
        List<CompanyPayment> payments = companyPaymentRepo.findByCompany(company);

        double totalAmount = 0;
        List<PaymentDto> paymentDtos = new ArrayList<>();
        for(CompanyPayment payment: payments) {
            PaymentDto paymentDto = new PaymentDto();
            paymentDto.setId(payment.getId());
            paymentDto.setDate(payment.getDate());
            paymentDto.setMode(payment.getMode().label);
            paymentDto.setAmount(payment.getAmount());
            paymentDto.setDescription(payment.getDescription());

            totalAmount = totalAmount + payment.getAmount();
            paymentDtos.add(paymentDto);
        }

        paymentsDto.setTotalAmount(totalAmount);
        paymentsDto.setPayments(paymentDtos.stream()
                .sorted(Comparator.comparing(PaymentDto::getId))
                .toList());
        return paymentsDto;
    }

    @Transactional
    public PaymentDto createPayment(long id, PaymentDto paymentDto) {
        Company company = getCompanyById(id);

        CompanyPayment payment = new CompanyPayment();
        payment.setCompany(company);
        payment.setDate(paymentDto.getDate());
        payment.setAmount(paymentDto.getAmount());
        payment.setMode(TransactionMode.fromLabel(paymentDto.getMode()));
        payment.setDescription(paymentDto.getDescription());
        CompanyPayment createdPayment = companyPaymentRepo.save(payment);
        return PaymentMapper.toDto(createdPayment);
    }

    @Transactional
    public PaymentDto updatePayment(PaymentDto paymentDto) {
        CompanyPayment payment = getPaymentById(paymentDto.getId());
        payment.setDate(paymentDto.getDate());
        payment.setAmount(paymentDto.getAmount());
        payment.setMode(TransactionMode.fromLabel(paymentDto.getMode()));
        payment.setDescription(paymentDto.getDescription());
        CompanyPayment savedPayment = companyPaymentRepo.save(payment);
        return PaymentMapper.toDto(savedPayment);
    }

    @Transactional
    public String deletePayment(long paymentId) {
        CompanyPayment payment = getPaymentById(paymentId);
        companyPaymentRepo.delete(payment);
        return "Payment with ID : " + paymentId + " has been deleted successfully.";
    }

    //private methods
    private CompanyDto addAdditionalInfo(Company company) {
        CompanyDto companyDto = new CompanyDto();
        companyDto.setId(company.getId());
        companyDto.setName(company.getName());

        PurchasesDto purchases = getPurchases(company.getId());
        companyDto.setTotalCases(purchases.getTotalCases());
        companyDto.setTotalPurchases(purchases.getTotalAmount());

        PaymentsDto payments = getPayments(company.getId());
        double balance = purchases.getTotalAmount() - payments.getTotalAmount();
        companyDto.setBalance(balance);

        CompanyAgent companyAgent = companyAgentRepo.findByCompanyAndAgent(company, null)
                .orElseThrow(() -> new SSResourceException("Unknown agent"));
        List<CompanyProductDto> products = agentProductService.getCompanyProducts(companyAgent.getId());
        companyDto.setAgentId(companyAgent.getId());
        companyDto.setTotalProducts(products.size());
        return companyDto;
    }

    private double getCaseAmount(CompanyCase companyCase) {
        int perCase = companyCase.getCostPrice().getCompanyProduct().getPerCase();
        int quantity = companyCase.getQuantity() * perCase;
        return quantity * companyCase.getCostPrice().getPrice();
    }

    private double getSubCaseAmount(CompanySubCase subCase) {
        List<CompanySubCaseItem> items = subCaseItemRepo.findBySubCase(subCase);
        double subCaseAmount = 0;
        for(CompanySubCaseItem item: items) {
            subCaseAmount = subCaseAmount + (item.getQuantity() * item.getCostPrice().getPrice());
        }
        return subCaseAmount;
    }

    private void validatePurchase(PurchaseDto purchase) {

        if(StringUtils.isBlank(purchase.getStatus())) {
            throw new SSProgrammingException("Status shouldn't be empty");
        }

        else if(PurchaseStatus.INCOMPLETE.label.equals(purchase.getStatus())) {
            List<String> errors = new ArrayList<>();
            if(purchase.getDate() == null) { errors.add("Date shouldn't be empty"); }
            if(purchase.getNoOfCases() < 1) { errors.add("NoOfCases shouldn't be empty"); }
            if(!errors.isEmpty()) {
                errors.stream().reduce((s1, s2) -> s1 + " | " + s2)
                        .ifPresent(errorMsg -> {
                            throw new SSProgrammingException(errorMsg);
                        });
            }
        }

        else if(PurchaseStatus.COMPLETED.label.equals(purchase.getStatus())) {
            List<String> errors = getErrors(purchase);
            if(!errors.isEmpty()) {
                errors.stream().reduce((s1, s2) -> s1 + " | " + s2)
                        .ifPresent(errorMsg -> {
                            throw new SSProgrammingException(errorMsg);
                        });
            }
        }
    }

    private List<String> getErrors(PurchaseDto purchase) {
        List<String> errors = new ArrayList<>();
        if(purchase.getDate() == null) { errors.add("Date shouldn't be empty"); }
        if(purchase.getNoOfCases() < 1) { errors.add("NoOfCases shouldn't be empty"); }
        if(purchase.getTransportCharge() < 1) { errors.add("TransportCharge shouldn't be empty"); }
        if(purchase.getTransportChargeLocal() < 1) { errors.add("TransportChargeLocal shouldn't be empty"); }

        int caseCount = 0;
        for (CaseDto caseDto: purchase.getCases()) {
            caseCount = caseCount + caseDto.getQuantity();
        }
        caseCount = caseCount + purchase.getSubCases().size();
        if(purchase.getNoOfCases() != caseCount) { errors.add("Case count doesn't match with NoOfCases"); }

        for(SubCaseDto subCaseDto: purchase.getSubCases()) {
            if(subCaseDto.getItems().isEmpty()) {
                errors.add("Some sub-cases are empty");
                break;
            }
        }

        return errors;
    }

    private void updateCaseInfo(CompanyPurchase purchase, List<CaseDto> caseDtos, List<CompanyCase> cases) {
        //remove missed cases
        List<Long> caseDtoIds = caseDtos.stream().map(CaseDto::getId).toList();
        List<CompanyCase> missedCases = cases.stream()
                .filter(companyCase -> !caseDtoIds.contains(companyCase.getId()))
                .toList();
        caseRepo.deleteAll(missedCases);

        //add new cases
        List<Long> caseIds = cases.stream().map(CompanyCase::getId).toList();
        List<CaseDto> newCaseDtos = caseDtos.stream()
                .filter(caseDto -> !caseIds.contains(caseDto.getId()))
                .toList();
        List<CompanyCase> newCases = new ArrayList<>();
        newCaseDtos.forEach(caseDto -> {
            CostPrice product = costPriceRepo.findById(caseDto.getProduct().getId())
                    .orElseThrow(() -> new SSResourceException("Unknown Cost Price Id : " + caseDto.getProduct().getId()));
            CompanyCase companyCase = new CompanyCase();
            companyCase.setPurchase(purchase);
            companyCase.setCostPrice(product);
            companyCase.setQuantity(caseDto.getQuantity());
            newCases.add(companyCase);
        });
        caseRepo.saveAll(newCases);

        //update existing cases
        Map<Long, CaseDto> existingCaseDtos = caseDtos.stream()
                .filter(caseDto -> caseIds.contains(caseDto.getId()))
                .collect(Collectors.toMap(CaseDto::getId, c -> c));
        cases.stream()
                .filter(companyCase -> caseDtoIds.contains(companyCase.getId()))
                .filter(companyCase -> {
                    CaseDto caseDto = existingCaseDtos.get(companyCase.getId());
                    return companyCase.getQuantity() != caseDto.getQuantity() ||
                            companyCase.getCostPrice().getId() != caseDto.getProduct().getId();
                })
                .forEach(companyCase -> {
                    CaseDto caseDto = existingCaseDtos.get(companyCase.getId());
                    CostPrice costPrice = costPriceRepo.findById(caseDto.getProduct().getId())
                            .orElseThrow(() -> new SSResourceException("Unknown CPP Id : " + caseDto.getProduct().getId()));
                    companyCase.setPurchase(purchase);
                    companyCase.setCostPrice(costPrice);
                    companyCase.setQuantity(caseDto.getQuantity());
                    caseRepo.save(companyCase);
                });
    }

    private void updateSubCaseInfo(CompanyPurchase updatedPurchase, List<SubCaseDto> subCaseDtos,
                                   List<CompanySubCase> subCases) {
        //remove missed cases
        List<Long> subCaseDtoIds = subCaseDtos.stream().map(SubCaseDto::getId).toList();
        List<CompanySubCase> missedSubCases = subCases.stream()
                .filter(subCase -> !subCaseDtoIds.contains(subCase.getId()))
                .toList();
        List<CompanySubCaseItem> subCaseItems = new ArrayList<>();
        missedSubCases.forEach(subCase -> {
            List<CompanySubCaseItem> items = subCaseItemRepo.findBySubCase(subCase);
            subCaseItems.addAll(items);
        });
        subCaseItemRepo.deleteAll(subCaseItems);
        subCaseRepo.deleteAll(missedSubCases);


        //add new cases
        List<Long> subCaseIds = subCases.stream().map(CompanySubCase::getId).toList();
        List<SubCaseDto> newSubCaseDtos = subCaseDtos.stream()
                .filter(subCaseDto -> !subCaseIds.contains(subCaseDto.getId()))
                .toList();
        newSubCaseDtos.forEach(subCaseDto -> {
            CompanySubCase subCase = new CompanySubCase();
            subCase.setPurchase(updatedPurchase);
            CompanySubCase updatedSubCase = subCaseRepo.save(subCase);

            subCaseDto.getItems().forEach(itemDto -> {
                CompanySubCaseItem item = new CompanySubCaseItem();
                CostPrice product = costPriceRepo.findById(itemDto.getProduct().getId())
                        .orElseThrow(() -> new SSResourceException("Unknown Cost Price Id : " + itemDto.getProduct().getId()));
                item.setSubCase(updatedSubCase);
                item.setCostPrice(product);
                item.setQuantity(itemDto.getQuantity());
                subCaseItemRepo.save(item);
            });
        });

        //update existing sub-cases
        Map<Long, SubCaseDto> subCaseMap = subCaseDtos.stream()
                .filter(subCaseDto -> subCaseIds.contains(subCaseDto.getId()))
                .collect(Collectors.toMap(SubCaseDto::getId, c -> c));
        subCases.stream()
                .filter(subCase -> subCaseMap.containsKey(subCase.getId()))
                .forEach(subCase -> {
                    SubCaseDto subCaseDto = subCaseMap.get(subCase.getId());
                    List<CompanySubCaseItem> items = subCaseItemRepo.findBySubCase(subCase);

                    Map<Long, Integer> itemDtoMap = new HashMap<>();
                    subCaseDto.getItems().forEach(itemDto -> itemDtoMap.put(
                            itemDto.getProduct().getId(), itemDto.getQuantity()));
                    Map<Long, Integer> itemMap = items.stream().collect(Collectors.toMap(
                            item -> item.getCostPrice().getId(),
                            CompanySubCaseItem::getQuantity
                    ));


                    //remove missing items
                    List<CompanySubCaseItem> missingItems = items.stream()
                            .filter(item -> !itemDtoMap.containsKey(item.getCostPrice().getId()))
                            .toList();
                    subCaseItemRepo.deleteAll(missingItems);

                    //add new items
                    Map<Long, Integer> newItems = new HashMap<>();
                    itemDtoMap.forEach((k, v) -> {
                        if(!itemMap.containsKey(k))
                            newItems.put(k, v);
                    });
                    newItems.forEach((k, v) -> {
                        CompanySubCaseItem item = new CompanySubCaseItem();
                        CostPrice product = costPriceRepo.findById(k)
                                .orElseThrow(() -> new SSResourceException("Unknown Cost Price Id : " + k));
                        item.setSubCase(subCase);
                        item.setCostPrice(product);
                        item.setQuantity(v);
                        subCaseItemRepo.save(item);
                    });

                    //update existing items
                    Map<Long, Integer> existingItems = new HashMap<>();
                    itemDtoMap.forEach((k, v) -> {
                        if(itemMap.containsKey(k))
                            existingItems.put(k, v);
                    });
                    items.stream()
                            .filter(item -> existingItems.containsKey(item.getCostPrice().getId()))
                            .filter(item -> item.getQuantity() != existingItems.get(item.getCostPrice().getId()))
                            .forEach(item -> {
                                item.setQuantity(existingItems.get(item.getCostPrice().getId()));
                                subCaseItemRepo.save(item);
                            });
                });
    }

    private CompanyPayment getPaymentById(long id) {
        return companyPaymentRepo.findById(id)
                .orElseThrow(() -> new SSResourceException("Unknown payment id : " + id));
    }

    private void validateName(String name) {
        List<String> companyNames = companyRepo.findAll().stream()
                .map(Company::getName)
                .map(String::toLowerCase)
                .map(String::trim)
                .toList();
        if(companyNames.contains(name.trim().toLowerCase())) {
            throw new SSProgrammingException("Duplicate company name.");
        }
    }
}
