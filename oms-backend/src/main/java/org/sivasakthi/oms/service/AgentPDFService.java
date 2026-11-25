package org.sivasakthi.oms.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.sivasakthi.oms.dto.*;
import org.sivasakthi.oms.entity.Company;
import org.sivasakthi.oms.entity.CompanyPurchase;
import org.sivasakthi.oms.enums.PurchaseStatus;
import org.sivasakthi.oms.exception.SSProgrammingException;
import org.sivasakthi.oms.repository.CompanyPurchaseRepo;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class AgentPDFService {

    private final CompanyService companyService;
    private final CompanyPurchaseRepo companyPurchaseRepo;

    private static final Font COURIER_MEDIUM_NORMAL = new Font(Font.FontFamily.COURIER, 11, Font.NORMAL);
    private static final Font COURIER_MEDIUM_BOLD = new Font(Font.FontFamily.COURIER, 11, Font.BOLD);
    private static final Font COURIER_SMALL = new Font(Font.FontFamily.COURIER, 10, Font.NORMAL);

    public byte[] generatePurchasePDF(long purchaseId, boolean isAgent) {
        //Retrieve purchase details
        PurchaseDto purchase = getPurchase(purchaseId, isAgent);
        if(purchase.getStatus().equals("Incomplete")) {
            throw new SSProgrammingException("Purchase is incomplete");
        }

        //Write PDF
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 30, 30, 40, 30);
        try {
            PdfWriter.getInstance(document, baos);
            document.open();
            addPurchaseHeader(document, purchase);
            addPurchaseItems(document, purchase);
            document.close();
        } catch (DocumentException e) {
            throw new SSProgrammingException("Unknown exception occurred - " + e.getLocalizedMessage());
        }
        return baos.toByteArray();
    }

    public byte[] generateBalanceSheet(long id, boolean isAgent) {
        //Get Transactions details
        String name = getName(id, isAgent);
        List<TransactionDto> transactions = getTransactions(id, isAgent);

        //Write PDF
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 30, 30, 40, 30);
        try {
            PdfWriter.getInstance(document, baos);
            document.open();
            addBalanceHeader(document, name);
            addTransactions(document, transactions);
            document.close();
        } catch (DocumentException e) {
            throw new SSProgrammingException("Unknown exception occurred - " + e.getLocalizedMessage());
        }
        return baos.toByteArray();
    }

    public byte[] generateAllPurchasePDF(long id, boolean isAgent) {
        //validate
        validateStatus(id, isAgent);

        //Write PDF
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 30, 30, 40, 30);
        try {
            PdfWriter.getInstance(document, baos);
            document.open();
            writeBalanceSheet(document, id, isAgent);
            writeAllPurchases(document, id, isAgent);
            document.close();
        } catch (DocumentException e) {
            throw new SSProgrammingException("Unknown exception occurred - " + e.getLocalizedMessage());
        }
        return baos.toByteArray();
    }

    private PurchaseDto getPurchase(long purchaseId, boolean isAgent) {
        if(isAgent) {
            return new PurchaseDto();
        } else {
            return companyService.getPurchaseById(purchaseId);
        }
    }

    private void addPurchaseHeader(Document document, PurchaseDto purchase) throws DocumentException {
        Paragraph header1 = new Paragraph("Anbe Shivam", COURIER_SMALL);
        header1.setAlignment(Element.ALIGN_CENTER);
        header1.setSpacingAfter(10);
        document.add(header1);

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new int[] {10, 60, 15, 15});

        //Line 1 - Name & purchaseId
        PdfPCell cell10 = new PdfPCell(new Phrase("Name  : ", COURIER_MEDIUM_NORMAL));
        cell10.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell10.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell10);

        /* String companyName = purchase.getName(); */
        PdfPCell cell11 = new PdfPCell(new Phrase("Vel", COURIER_MEDIUM_NORMAL));
        cell11.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell11.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell11);

        PdfPCell cell12 = new PdfPCell(new Phrase("No    : ", COURIER_MEDIUM_NORMAL));
        cell12.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell12.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell12);

        PdfPCell cell13 = new PdfPCell(new Phrase(String.valueOf(purchase.getId()), COURIER_MEDIUM_NORMAL));
        cell13.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell13.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell13);

        //Line 2 - Cases & Order date
        PdfPCell cell20 = new PdfPCell(new Phrase("Cases : ", COURIER_MEDIUM_NORMAL));
        cell20.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell20.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell20);

        PdfPCell cell21 = new PdfPCell(new Phrase(String.valueOf(purchase.getNoOfCases()), COURIER_MEDIUM_NORMAL));
        cell21.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell21.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell21);

        PdfPCell cell22 = new PdfPCell(new Phrase("Date  : ", COURIER_MEDIUM_NORMAL));
        cell22.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell22.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell22);

        PdfPCell cell23 = new PdfPCell(new Phrase(purchase.getDate().toString(), COURIER_MEDIUM_NORMAL));
        cell23.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell23.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell23);

        document.add(table);
    }

    private void addPurchaseItems(Document document, PurchaseDto purchase) throws DocumentException {
        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        table.setWidths(new int[] {5, 30, 13, 13, 10, 10, 14});
        table.setSpacingBefore(10);

        //Table header
        PdfPCell cell00 = new PdfPCell(new Phrase("#", COURIER_MEDIUM_NORMAL));
        cell00.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell00.setBorder(Rectangle.BOTTOM);
        cell00.setPaddingBottom(6);
        table.addCell(cell00);

        PdfPCell cell01 = new PdfPCell(new Phrase("Product Name", COURIER_MEDIUM_NORMAL));
        cell01.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell01.setBorder(Rectangle.BOTTOM);
        cell01.setPaddingBottom(6);
        table.addCell(cell01);

        PdfPCell cell02 = new PdfPCell(new Phrase("Price", COURIER_MEDIUM_NORMAL));
        cell02.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell02.setBorder(Rectangle.BOTTOM);
        cell02.setPaddingBottom(6);
        table.addCell(cell02);

        PdfPCell cell03 = new PdfPCell(new Phrase("Per Case", COURIER_MEDIUM_NORMAL));
        cell03.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell03.setBorder(Rectangle.BOTTOM);
        cell03.setPaddingBottom(6);
        table.addCell(cell03);

        PdfPCell cell04 = new PdfPCell(new Phrase("C.Qty", COURIER_MEDIUM_NORMAL));
        cell04.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell04.setBorder(Rectangle.BOTTOM);
        cell04.setPaddingBottom(6);
        table.addCell(cell04);

        PdfPCell cell05 = new PdfPCell(new Phrase("P.Qty", COURIER_MEDIUM_NORMAL));
        cell05.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell05.setBorder(Rectangle.BOTTOM);
        cell05.setPaddingBottom(6);
        table.addCell(cell05);

        PdfPCell cell06 = new PdfPCell(new Phrase("Amount", COURIER_MEDIUM_NORMAL));
        cell06.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell06.setBorder(Rectangle.BOTTOM);
        cell06.setPaddingBottom(6);
        table.addCell(cell06);
        table.setHeaderRows(1);

        AtomicReference<Double> totalAmount = new AtomicReference<>((double) 0);
        DecimalFormat df = new DecimalFormat("0.00");

        //Table rows
        List<CaseDto> cases = purchase.getCases();
        for (int i = 0; i < cases.size(); i++) {
            CaseDto caseDto = cases.get(i);

            PdfPCell cell0 = new PdfPCell(new Phrase(String.valueOf(i + 1), COURIER_MEDIUM_NORMAL));
            cell0.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell0.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell0);

            String productName = caseDto.getProduct().getName();
            PdfPCell cell1 = new PdfPCell(new Phrase(productName, COURIER_MEDIUM_NORMAL));
            cell1.setHorizontalAlignment(Element.ALIGN_LEFT);
            cell1.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell1);

            double price = caseDto.getProduct().getPrice();
            PdfPCell cell2 = new PdfPCell(new Phrase(df.format(price), COURIER_MEDIUM_NORMAL));
            cell2.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell2.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell2);

            int perCase = caseDto.getProduct().getPerCase();
            PdfPCell cell3 = new PdfPCell(new Phrase(String.valueOf(perCase), COURIER_MEDIUM_NORMAL));
            cell3.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell3.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell3);

            String qtyInCase =  String.valueOf(caseDto.getQuantity());
            PdfPCell cell4 = new PdfPCell(new Phrase(qtyInCase, COURIER_MEDIUM_NORMAL));
            cell4.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell4.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell4);

            PdfPCell cell5 = new PdfPCell(new Phrase("", COURIER_MEDIUM_NORMAL));
            cell5.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell5.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell5);

            double amount = caseDto.getQuantity() * caseDto.getProduct().getPerCase() *
                    caseDto.getProduct().getPrice();

            amount = Math.round(amount * 100) / 100.0;
            PdfPCell cell6 = new PdfPCell(new Phrase(df.format(amount), COURIER_MEDIUM_NORMAL));
            cell6.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell6.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell6);
            totalAmount.set(totalAmount.get() + amount);
        }

        int index = cases.size();
        List<SubCaseDto> subCases = purchase.getSubCases();
        for (SubCaseDto subCase : subCases) {
            List<SubCaseItemDto> items = subCase.getItems();
            for (SubCaseItemDto item : items) {
                CompanyProductDto product = item.getProduct();
                index = index + 1;
                PdfPCell cell0 = new PdfPCell(new Phrase(String.valueOf(index), COURIER_MEDIUM_NORMAL));
                cell0.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell0.setBorder(Rectangle.NO_BORDER);
                table.addCell(cell0);

                String productName = product.getName();
                PdfPCell cell1 = new PdfPCell(new Phrase(productName, COURIER_MEDIUM_NORMAL));
                cell1.setHorizontalAlignment(Element.ALIGN_LEFT);
                cell1.setBorder(Rectangle.NO_BORDER);
                table.addCell(cell1);

                double price = product.getPrice();
                PdfPCell cell2 = new PdfPCell(new Phrase(df.format(price), COURIER_MEDIUM_NORMAL));
                cell2.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell2.setBorder(Rectangle.NO_BORDER);
                table.addCell(cell2);

                int perCase = product.getPerCase();
                PdfPCell cell3 = new PdfPCell(new Phrase(String.valueOf(perCase), COURIER_MEDIUM_NORMAL));
                cell3.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell3.setBorder(Rectangle.NO_BORDER);
                table.addCell(cell3);

                PdfPCell cell4 = new PdfPCell(new Phrase("", COURIER_MEDIUM_NORMAL));
                cell4.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell4.setBorder(Rectangle.NO_BORDER);
                table.addCell(cell4);

                PdfPCell cell5 = new PdfPCell(new Phrase(String.valueOf(item.getQuantity()), COURIER_MEDIUM_NORMAL));
                cell5.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell5.setBorder(Rectangle.NO_BORDER);
                table.addCell(cell5);

                double amount = item.getQuantity() * product.getPrice();

                amount = Math.round(amount * 100) / 100.0;
                PdfPCell cell6 = new PdfPCell(new Phrase(df.format(amount), COURIER_MEDIUM_NORMAL));
                cell6.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell6.setBorder(Rectangle.NO_BORDER);
                table.addCell(cell6);
                totalAmount.set(totalAmount.get() + amount);
            }
        }

        PdfPCell totalAmt1 = new PdfPCell(new Phrase("", COURIER_MEDIUM_NORMAL));
        totalAmt1.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalAmt1.setBorder(Rectangle.NO_BORDER);
        totalAmt1.setColspan(5);
        totalAmt1.setPaddingTop(6);
        table.addCell(totalAmt1);

        PdfPCell totalAmt2 = new PdfPCell(new Phrase("Total", COURIER_MEDIUM_BOLD));
        totalAmt2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalAmt2.setBorder(Rectangle.NO_BORDER);
        totalAmt2.setPaddingTop(6);
        table.addCell(totalAmt2);

        PdfPCell totalAmt3 = new PdfPCell(new Phrase(df.format(totalAmount.get()), COURIER_MEDIUM_BOLD));
        totalAmt3.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalAmt3.setBorder(Rectangle.NO_BORDER);
        totalAmt3.setPaddingTop(6);
        table.addCell(totalAmt3);

        document.add(table);
    }

    private List<TransactionDto> getTransactions(long id, boolean isAgent) {
        if(isAgent) {
            return new ArrayList<>();
        } else {
            return companyService.getTransactions(id);
        }
    }

    private String getName(long id, boolean isAgent) {
        if(isAgent) {
            return "";
        } else {
            return companyService.getCompanyById(id).getName();
        }
    }

    private void addBalanceHeader(Document document, String name) throws DocumentException {
        Paragraph header1 = new Paragraph("Anbe Shivam", COURIER_SMALL);
        header1.setAlignment(Element.ALIGN_CENTER);
        header1.setSpacingAfter(10);
        document.add(header1);

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new int[] {10, 60, 15, 15});

        //Line 1 - Name & purchaseId
        PdfPCell cell10 = new PdfPCell(new Phrase("Name  : ", COURIER_MEDIUM_NORMAL));
        cell10.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell10.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell10);

        PdfPCell cell11 = new PdfPCell(new Phrase(name, COURIER_MEDIUM_NORMAL));
        cell11.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell11.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell11);

        PdfPCell cell12 = new PdfPCell(new Phrase("Date   : ", COURIER_MEDIUM_NORMAL));
        cell12.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell12.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell12);

        PdfPCell cell13 = new PdfPCell(new Phrase(LocalDate.now().toString(), COURIER_MEDIUM_NORMAL));
        cell13.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell13.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell13);

        document.add(table);
    }

    private void addTransactions(Document document, List<TransactionDto> transactions) throws DocumentException {
        DecimalFormat df = new DecimalFormat("0.00");

        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        table.setWidths(new int[] {10, 15, 15, 15, 15, 15, 15});
        table.setSpacingBefore(10);

        //Table header
        PdfPCell cell00 = new PdfPCell(new Phrase("#", COURIER_MEDIUM_NORMAL));
        cell00.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell00.setBorder(Rectangle.BOTTOM);
        cell00.setPaddingBottom(6);
        table.addCell(cell00);

        PdfPCell cell01 = new PdfPCell(new Phrase("Date", COURIER_MEDIUM_NORMAL));
        cell01.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell01.setBorder(Rectangle.BOTTOM);
        cell01.setPaddingBottom(6);
        table.addCell(cell01);

        PdfPCell cell02 = new PdfPCell(new Phrase("Count", COURIER_MEDIUM_NORMAL));
        cell02.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell02.setBorder(Rectangle.BOTTOM);
        cell02.setPaddingBottom(6);
        table.addCell(cell02);

        PdfPCell cell03 = new PdfPCell(new Phrase("Purchase", COURIER_MEDIUM_NORMAL));
        cell03.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell03.setBorder(Rectangle.BOTTOM);
        cell03.setPaddingBottom(6);
        table.addCell(cell03);

        PdfPCell cell04 = new PdfPCell(new Phrase("Count", COURIER_MEDIUM_NORMAL));
        cell04.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell04.setBorder(Rectangle.BOTTOM);
        cell04.setPaddingBottom(6);
        table.addCell(cell04);

        PdfPCell cell05 = new PdfPCell(new Phrase("Payment", COURIER_MEDIUM_NORMAL));
        cell05.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell05.setBorder(Rectangle.BOTTOM);
        cell05.setPaddingBottom(6);
        table.addCell(cell05);

        PdfPCell cell06 = new PdfPCell(new Phrase("Balance", COURIER_MEDIUM_NORMAL));
        cell06.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell06.setBorder(Rectangle.BOTTOM);
        cell06.setPaddingBottom(6);
        table.addCell(cell06);
        table.setHeaderRows(1);

        //Table rows
        for (int i = 0; i < transactions.size(); i++) {
            TransactionDto transaction = transactions.get(i);

            PdfPCell cell0 = new PdfPCell(new Phrase(String.valueOf(i + 1), COURIER_MEDIUM_NORMAL));
            cell0.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell0.setBorder(Rectangle.NO_BORDER);
            if(i == transactions.size()-1)
                cell0.setPaddingBottom(6);
            table.addCell(cell0);

            String date = transaction.getDate().toString();
            PdfPCell cell1 = new PdfPCell(new Phrase(date, COURIER_MEDIUM_NORMAL));
            cell1.setHorizontalAlignment(Element.ALIGN_LEFT);
            cell1.setBorder(Rectangle.NO_BORDER);
            if(i == transactions.size()-1)
                cell1.setPaddingBottom(6);
            table.addCell(cell1);

            String purchaseCount = String.valueOf(transaction.getPurchases().size());
            PdfPCell cell2 = new PdfPCell(new Phrase(purchaseCount, COURIER_MEDIUM_NORMAL));
            cell2.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell2.setBorder(Rectangle.NO_BORDER);
            if(i == transactions.size()-1)
                cell2.setPaddingBottom(6);
            table.addCell(cell2);

            double totalPurchases = transaction.getTotalPurchases();
            PdfPCell cell3 = new PdfPCell(new Phrase(df.format(totalPurchases), COURIER_MEDIUM_NORMAL));
            cell3.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell3.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell3);

            String paymentCount = String.valueOf(transaction.getPayments().size());
            PdfPCell cell4 = new PdfPCell(new Phrase(paymentCount, COURIER_MEDIUM_NORMAL));
            cell4.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell4.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell4);

            double totalPayments = transaction.getTotalPayments();
            PdfPCell cell5 = new PdfPCell(new Phrase(df.format(totalPayments), COURIER_MEDIUM_NORMAL));
            cell5.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell5.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell5);

            double balance = transaction.getBalance();
            PdfPCell cell6 = new PdfPCell(new Phrase(df.format(balance), COURIER_MEDIUM_NORMAL));
            cell6.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell6.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell6);
        }

        PdfPCell totalAmt1 = new PdfPCell(new Phrase("", COURIER_MEDIUM_NORMAL));
        totalAmt1.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalAmt1.setBorder(Rectangle.TOP);
        totalAmt1.setColspan(5);
        table.addCell(totalAmt1);

        PdfPCell totalAmt2 = new PdfPCell(new Phrase("Balance", COURIER_MEDIUM_BOLD));
        totalAmt2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalAmt2.setBorder(Rectangle.TOP);
        table.addCell(totalAmt2);

        PdfPCell totalAmt3 = new PdfPCell(new Phrase(df.format(transactions.getLast().getBalance()), COURIER_MEDIUM_BOLD));
        totalAmt3.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totalAmt3.setBorder(Rectangle.TOP);
        table.addCell(totalAmt3);
        document.add(table);
    }

    private void validateStatus(long id, boolean isAgent) {
        if(isAgent) {
            //TODO: add agent validation
        }  else {
            Company company = companyService.getCompanyById(id);
            companyPurchaseRepo.findByCompany(company)
                    .forEach(purchase -> {
                        if(purchase.getStatus() == PurchaseStatus.INCOMPLETE)
                            throw new SSProgrammingException("Some Purchases are incomplete.");
                    });

        }
    }

    private void writeAllPurchases(Document document, long id, boolean isAgent) throws DocumentException {
        List<Long> purchaseIds = getPurchaseIds(id, isAgent);

        for (Long purchaseId : purchaseIds) {
            PurchaseDto purchase = getPurchase(purchaseId, isAgent);
            document.newPage();
            addPurchaseHeader(document, purchase);
            addPurchaseItems(document, purchase);
        }
    }

    private List<Long> getPurchaseIds(long id, boolean isAgent) {
        if(isAgent) {
            //TODO: add agent logic
            return new ArrayList<>();
        } else {
            Company company = companyService.getCompanyById(id);
            return companyPurchaseRepo.findByCompany(company).stream()
                    .sorted(Comparator.comparing(CompanyPurchase::getDate))
                    .map(CompanyPurchase::getId)
                    .toList();
        }
    }

    private void writeBalanceSheet(Document document, long id, boolean isAgent) throws DocumentException {
        //Get Transactions details
        String name = getName(id, isAgent);
        List<TransactionDto> transactions = getTransactions(id, isAgent);

        //write PDF
        addBalanceHeader(document, name);
        addTransactions(document, transactions);
    }
}
