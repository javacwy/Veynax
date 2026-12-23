package com.abc.SpringBootSecqurityEx.dtos;
import jakarta.validation.constraints.*;
import java.util.Map;
public final class PartMasterDtos {
 private PartMasterDtos(){}
 public record Category(Long id,String prefix,String name,String nameTemplate,boolean active,int sortOrder){}
 public record Type(Long id,Long categoryId,String code,String name,String description,String definingValues,String approverRole,boolean active){}
 public record Attribute(String key,String label,String dataType,String unit,String options,boolean required,String group,String helpText,boolean defining,Integer summaryOrder,int displayOrder){}
 public record CompatibilityInput(@NotNull Long vehicleModelId,String modelYear,String generation,String grade,String engineNote){}
 public record SupplierInput(@NotNull Long supplierId,String supplierPartNumber,String manufacturer,java.math.BigDecimal purchasePrice,String currency,Integer leadTimeDays,java.math.BigDecimal moq,boolean preferred){}
 public record CreatePart(@NotNull Long categoryId,@NotNull Long typeId,@NotBlank @Size(max=150) String name,String description,@NotBlank @Size(max=10) String uom,String oemPartNumber,String sourcing,java.math.BigDecimal standardCost,@NotNull Map<String,Object> attributes,String revision,java.util.List<CompatibilityInput> compatibility,java.util.List<SupplierInput> suppliers){}
 public record PartResult(Long id,String code,String legacyCode,String name,String description,String uom,String status,String revision,String specSummary,Long categoryId,String categoryName,Long typeId,String typeCode){}
 public record ActivationSubmission(Long partId,String partCode,String partStatus,Long approvalId,String requiredRole){}
 public record ClassifyPart(@NotNull Long categoryId,@NotNull Long typeId,@NotNull Map<String,Object> attributes){}
 public record ApproverRoleRequest(@NotBlank String role){}
}
