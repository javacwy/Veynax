package com.abc.SpringBootSecqurityEx.entity;
import jakarta.persistence.*;import lombok.*;import java.time.Instant;
@Entity @Table(name="part_change_log",indexes=@Index(name="idx_part_change_time",columnList="part_id,changed_at")) @Getter @Setter @NoArgsConstructor
public class PartChangeLog{@Id @GeneratedValue(strategy=GenerationType.IDENTITY)private Long id;@ManyToOne(fetch=FetchType.LAZY,optional=false)@JoinColumn(name="part_id",nullable=false)private Part part;@Column(name="changed_by",nullable=false,length=100)private String changedBy;@Column(name="changed_at",nullable=false)private Instant changedAt;@Column(nullable=false,length=80)private String field;@Column(length=2000)private String oldValue;@Column(length=2000)private String newValue;}
