package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.enums.ERole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.Set;

/**
 * Single place for role-based post-login landing choices.
 * Department-prefixed route strings intentionally match menu.config.ts slugs;
 * update both route lists together when a department/module slug changes.
 */
@Service
public class LandingService {
 private final String defaultRoute;
 public LandingService(@Value("${landing.default-route:/dashboard}") String defaultRoute){this.defaultRoute=defaultRoute;}
 public String routeFor(Set<ERole> roles){
  if(roles==null||roles.isEmpty())return defaultRoute;
  if(roles.contains(ERole.SUPER_ADMIN)||roles.contains(ERole.FACTORY_ADMIN)||roles.contains(ERole.MANAGER))return defaultRoute;
  if(roles.contains(ERole.PURCHASE_OFFICER))return "/parts-supply-chain/parts-catalog";
  if(roles.contains(ERole.QUALITY_INSPECTOR))return "/quality/inspection-plans";
  if(roles.contains(ERole.SALES_MANAGER))return "/sales-service/customers";
  if(roles.contains(ERole.HR_MANAGER))return "/hr-staff/employee-management";
  if(roles.contains(ERole.FINANCE_MANAGER))return "/finance-accounts/accounts";
  if(roles.contains(ERole.SUPERVISOR)||roles.contains(ERole.OPERATOR))return "/production-assembly/production-plans";
  if(roles.contains(ERole.VIEWER))return "/insights-admin/reports";
  return defaultRoute;
 }
}
