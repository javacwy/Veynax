package com.abc.SpringBootSecqurityEx.entity;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="part_code_counter",uniqueConstraints=@UniqueConstraint(name="uk_part_counter",columnNames={"category_prefix","type_code"}))
@Getter @Setter @NoArgsConstructor
public class PartCodeCounter {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="category_prefix",nullable=false,length=3) private String categoryPrefix;
 @Column(name="type_code",nullable=false,length=10) private String typeCode;
 @Column(name="next_number",nullable=false) private long nextNumber;
}
