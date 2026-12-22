package com.abc.SpringBootSecqurityEx.dtos;
import jakarta.validation.constraints.*;
import java.util.Map;
public final class PartMasterDtos {
 private PartMasterDtos(){}
 public record Category(Long id,String prefix,String name,String nameTemplate,boolean active,int sortOrder){}
 public record Type(Long id,Long categoryId,String code,String name,String description,String definingValues,boolean active){}
 public record CreatePart(@NotNull Long categoryId,@NotNull Long typeId,@NotBlank @Size(max=150) String name,String description,@NotBlank @Size(max=10) String uom,String oemPartNumber,String sourcing,@NotNull Map<String,Object> attributes,String revision){}
 public record PartResult(Long id,String code,String legacyCode,String name,String description,String uom,String status,String revision,String specSummary,Long categoryId,String categoryName,Long typeId,String typeCode){}
}
