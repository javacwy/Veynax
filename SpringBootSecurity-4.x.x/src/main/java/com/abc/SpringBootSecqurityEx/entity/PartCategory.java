package com.abc.SpringBootSecqurityEx.entity;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="part_category", uniqueConstraints=@UniqueConstraint(name="uk_part_category_prefix",columnNames="prefix"))
@Getter @Setter @NoArgsConstructor @EntityListeners(org.springframework.data.jpa.domain.support.AuditingEntityListener.class)
public class PartCategory extends BaseEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=3) private String prefix;
 @Column(nullable=false,length=100) private String name;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="parent_id") private PartCategory parent;
 @Column(name="name_template",length=500) private String nameTemplate;
 @Column(nullable=false) private boolean active=true;
 @Column(name="sort_order",nullable=false) private int sortOrder;
}
