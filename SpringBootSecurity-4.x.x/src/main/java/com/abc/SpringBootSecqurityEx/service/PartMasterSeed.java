package com.abc.SpringBootSecqurityEx.service;
import com.abc.SpringBootSecqurityEx.entity.*;
import com.abc.SpringBootSecqurityEx.repository.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
@Component public class PartMasterSeed implements ApplicationRunner {
 private final PartCategoryRepository categories; private final PartTypeRepository types; private final PartRepository parts; private final ObjectMapper mapper;
 public PartMasterSeed(PartCategoryRepository c,PartTypeRepository t,PartRepository p,ObjectMapper mapper){categories=c;types=t;parts=p;this.mapper=mapper;}
 @Override @Transactional public void run(ApplicationArguments args){String[][] data={{"ENG","Engine"},{"TRN","Transmission"},{"BRK","Brake"},{"SUS","Suspension"},{"STR","Steering"},{"ELC","Electrical"},{"COL","Cooling"},{"FUL","Fuel System"},{"BDY","Body & Exterior"},{"INT","Interior"},{"HVC","HVAC"},{"EXH","Exhaust"},{"FST","Fasteners"},{"CON","Consumables"},{"WHL","Wheels & Tires"}};Map<String,PartCategory> found=new HashMap<>();int order=0;for(String[] row:data){PartCategory c=categories.findByPrefixIgnoreCase(row[0]).orElseGet(()->{PartCategory n=new PartCategory();n.setPrefix(row[0]);n.setName(row[1]);n.setSortOrder(0);return n;});if(c.getId()==null){c.setSortOrder(order);c=categories.save(c);}found.put(row[0],c);order++;}String[][] engines={{"VVTI","1.5L Petrol VVT-i","{\"displacementCc\":1496,\"cylinders\":4,\"layout\":\"Inline\",\"fuelType\":\"Petrol\",\"valveTechnology\":\"VVT-i\",\"aspiration\":\"Naturally Aspirated\",\"hybrid\":false}"},{"DVVTI","1.5L Petrol Dual VVT-i","{\"displacementCc\":1496,\"cylinders\":4,\"layout\":\"Inline\",\"fuelType\":\"Petrol\",\"valveTechnology\":\"Dual VVT-i\",\"aspiration\":\"Naturally Aspirated\",\"hybrid\":false}"},{"VVTIH","VVT-i Hybrid","{\"valveTechnology\":\"VVT-i\",\"hybrid\":true}"},{"TVVTI","Turbo VVT-i","{\"valveTechnology\":\"VVT-i\",\"aspiration\":\"Turbocharged\"}"},{"D4D","Diesel D-4D","{\"fuelType\":\"Diesel\"}"}};for(String[] row:engines)if(types.findByCategoryIdAndCodeIgnoreCase(found.get("ENG").getId(),row[0]).isEmpty()){PartType t=new PartType();t.setCategory(found.get("ENG"));t.setCode(row[0]);t.setName(row[1]);try{t.setDefiningValues(mapper.readValue(row[2],mapper.getTypeFactory().constructMapType(LinkedHashMap.class,String.class,Object.class)));}catch(Exception ex){throw new IllegalStateException(ex);}types.save(t);}parts.findAll().stream().filter(p->p.getLegacyCode()==null&&p.getPartCategory()==null).forEach(p->p.setLegacyCode(p.getPartCode()));}
}
