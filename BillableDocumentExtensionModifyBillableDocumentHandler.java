package customer.subscriptionbill.handlers;

import cds.gen.sap.billing.sb.extensibility.billabledocumentextension.BillableDocumentExtension_;
import cds.gen.sap.billing.sb.extensibility.billabledocumentextension.CustomReference;
import cds.gen.sap.billing.sb.extensibility.billabledocumentextension.DBDRCrteFrmExtBllbleDocItmPP2;
import cds.gen.sap.billing.sb.extensibility.billabledocumentextension.DBDRCrteFrmExtBllbleDocPP2;
import cds.gen.sap.billing.sb.extensibility.billabledocumentextension.DBDRCrteFrmExtTextPP2;
import cds.gen.sap.billing.sb.extensibility.billabledocumentextension.ModifyBillableDocumentContext;

import com.sap.cds.services.ErrorStatuses;
import com.sap.cds.services.ServiceException;
import com.sap.cds.services.handler.EventHandler;
import com.sap.cds.services.handler.annotations.On;
import com.sap.cds.services.handler.annotations.ServiceName;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
@ServiceName(BillableDocumentExtension_.CDS_NAME)
public class BillableDocumentExtensionModifyBillableDocumentHandler implements EventHandler {
  @On
  public void handleModifyBillableDocument(ModifyBillableDocumentContext context) {
    // Your code goes here
    DBDRCrteFrmExtBllbleDocPP2 billableDocument = context.getBillableDocument();
    // map billable document items by referenceDocumentItem
    Map<String, DBDRCrteFrmExtBllbleDocItmPP2> billableDocumentItems = billableDocument.getItem().stream()
        .collect(Collectors.toMap(DBDRCrteFrmExtBllbleDocItmPP2::getReferenceDocumentItem, item -> item));
    context.getBill().getBillItems().forEach(billItem -> {
      Integer itemLineNumber = billItem.getLineNumber();
      billItem.getCharges().forEach(charge -> {
        Integer chargeLineNumber = charge.getLineNumber();
        // concat referenceDocumentItem by using itemLineNumber and chargeLineNumber
        // from the bill
        String referenceDocumentItem = String.format("%02d%04d", itemLineNumber % 100, chargeLineNumber);
        DBDRCrteFrmExtBllbleDocItmPP2 billableDocumentItem = billableDocumentItems.get(referenceDocumentItem);
        if (billableDocumentItem == null) {
          throw new ServiceException(ErrorStatuses.BAD_REQUEST,
              "Expected 1 billable item with referenceDocumentItem '{}' but found none", referenceDocumentItem);
        }
        // billableDocumentItem.setCustomerPaymentTerms("N300");
        /*
         * Map<String, CustomReference> customReferences =
         * billItem.getCustomReferences().stream()
         * .collect(Collectors.toMap(CustomReference::getTypeCode, customReference ->
         * customReference));
         * String targetTypeCode = "YY1_PAYMENT_TERMS";
         * CustomReference customreference = customReferences.get(targetTypeCode);
         * if (customreference != null) {
         * String paymentTerms = customreference.getId();
         * if (paymentTerms != null) {
         * billableDocumentItem.setCustomerPaymentTerms(paymentTerms);
         * paymentTerms = null;
         * }
         * customreference = null; }
         */

        /*
         * LocalDate originalDate = billableDocumentItem.getBillingDocumentDate();
         * LocalDate updatedDate = originalDate.withDayOfMonth(15);
         * 
         * billableDocumentItem.setBillingDocumentDate(updatedDate);
         */
        Map<String, CustomReference> customReferences = billItem.getCustomReferences().stream()
            .collect(Collectors.toMap(CustomReference::getTypeCode, Function.identity(),
                (existing, replacement) -> existing));

        CustomReference customReference = customReferences.get("YY1_PAYMENTTERM");

        if (customReference != null && customReference.getId() != null) {
          billableDocumentItem.setCustomerPaymentTerms(customReference.getId());
        }
        CustomReference billingType = customReferences.get("YY1_BILLTYPESBITEM");

        if (billingType != null && billingType.getId() != null) {
          //billableDocumentItem.setYy1BillingtypeBdi(billingType.getId());
          //billableDocumentItem.setYy1BillingtypeSoitemBdi(billingType.getId());
          billableDocumentItem.setYy1BilltypeitemBdi(billingType.getId());
        }

      });
    });
    context.setBillableDocument(billableDocument);
    context.setResult(billableDocument);
    context.setCompleted();
  }
}
