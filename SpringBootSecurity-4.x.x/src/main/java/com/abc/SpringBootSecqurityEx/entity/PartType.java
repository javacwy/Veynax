package com.abc.SpringBootSecqurityEx.entity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.Map;
@Entity @Table(name="part_type",uniqueConstraints=@UniqueConstraint(name="uk_part_type_category_code",columnNames={"category_id","code"}))
@Getter @Setter @NoArgsConstructor
public class PartType extends BaseEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="category_id",nullable=false) private PartCategory category;
 @Column(nullable=false,length=10) private String code;
 @Column(nullable=false,length=120) private String name;
 @Column(length=500) private String description;
 @Column(name="approver_role",length=40) private String approverRole="PROCUREMENT_MANAGER";
 @JdbcTypeCode(SqlTypes.JSON)
 @Column(name="defining_values",columnDefinition="jsonb")
 private Map<String,Object> definingValues;
 @Column(nullable=false) private boolean active=true;
}
