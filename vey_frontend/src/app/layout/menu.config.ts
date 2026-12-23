export type AppRole='SUPER_ADMIN'|'FACTORY_ADMIN'|'MANAGER'|'PURCHASE_OFFICER'|'SUPERVISOR'|'OPERATOR'|'QUALITY_INSPECTOR'|'SALES_MANAGER'|'HR_MANAGER'|'FINANCE_MANAGER'|'VIEWER'|'PROCUREMENT_MANAGER';
export interface ModuleMenuItem { readonly label:string; readonly short?:string; readonly slug:string; readonly icon:string; readonly route:string; readonly department:string; readonly departmentSlug:string; readonly roles:readonly AppRole[]; readonly description?:string; readonly plannedFeatures?:readonly string[]; }
export interface DepartmentMenu { readonly label:string; readonly slug:string; readonly icon:string; readonly modules:readonly ModuleMenuItem[]; }
type Seed=Omit<ModuleMenuItem,'route'|'department'|'departmentSlug'>;
const admins:readonly AppRole[]=['SUPER_ADMIN','FACTORY_ADMIN'];
const manager:readonly AppRole[]=['SUPER_ADMIN','FACTORY_ADMIN','MANAGER'];
const moduleDescriptions:Record<string,string>={
 'parts-catalog':'Browse, search and view part details. Read-only; parts are created in Part Master.',
 'part-master':'Create and maintain parts, technical specifications, compatibility and suppliers.',
 inventory:'Stock levels and locations.',
 'stock-transactions':'Stock receipts, issues, transfers and adjustments.',
 'purchase-requisitions':'Create and track requests to purchase parts and services.',
 'rfq-quotations':'Request supplier quotations and compare commercial offers.',
 procurement:'Coordinate sourcing, supplier selection and purchasing activity.',
 'purchase-orders':'Create and track supplier purchase orders through receipt.',
 'shipment-import':'Track inbound shipments, imports and expected arrivals.',
 grn:'Record and review goods received against purchase orders.',
 mrp:'Calculate material requirements from production demand and inventory.',
 'stock-reports':'Review inventory balances and stock movement reports.',
 'vehicle-models':'Maintain vehicle model master records and specifications.',
 'variants-grades':'Configure vehicle variants and grades against their bills of materials.',
 'vehicle-configuration':'Maintain vehicle configuration options and combinations.',
 bom:'Define component quantities and effective dates for vehicle and part assemblies.',
 'manufacturing-routing':'Define production operations, work centres and their sequence.',
 'engineering-changes':'Manage engineering change proposals and their review status.',
 'engineering-approvals':'Review engineering changes awaiting approval.',
 'production-plans':'Plan production quantities, models, lines and dates.',
 scheduling:'Schedule production plans and work across available lines.',
 'work-orders':'Release and track production work orders and output.',
 'assembly-lines':'Maintain assembly line definitions and operating assignments.',
 'work-stations':'Maintain factory work stations and work-centre assignments.',
 'material-issue-return':'Issue work-order materials, record consumption, and return unused parts.',
 'assembly-execution':'Record progress of vehicle assembly operations.',
 'parts-consumption':'Track parts consumed against production work.',
 'production-tracking':'Review production output and work-order progress.',
 'inspection-plans':'Define inspection checkpoints and acceptance criteria.',
 'incoming-inspection':'Record inspection results for incoming materials and parts.',
 'in-process-inspection':'Record quality checks during manufacturing.',
 'final-inspection':'Record final vehicle inspection results before release.',
 defects:'Track reported defects, severity and disposition.',
 ncr:'Manage non-conformance containment, investigation and closure.',
 rework:'Track rework required to resolve production quality issues.',
 'vin-management':'Register and search vehicle identification numbers.',
 'vehicle-genealogy':'Trace vehicles to their production and component records.',
 'vehicle-history':'View the complete lifecycle history of a vehicle by VIN.',
 'finished-vehicles':'Review completed vehicles awaiting allocation or dispatch.',
 'vehicle-yard':'Track finished vehicles assigned to yard locations.',
 'vehicle-allocation':'Allocate finished vehicles to customer or dealer orders.',
 dispatch:'Record and track vehicle dispatches.',
 customers:'Maintain customer records used by sales and service.',
 dealers:'Maintain dealer accounts and contact information.',
 'vehicle-pricing':'Set vehicle prices by model, grade, and dealer.',
 'sales-orders':'Create and track customer vehicle orders.',
 payments:'Record and review sales and dealer payments.',
 delivery:'Coordinate vehicle delivery milestones and completion.',
 warranty:'Track warranty coverage and claims.',
 'service-history':'Review vehicle after-sales service records.',
 'assets-equipment':'Maintain factory assets, equipment and operating status.',
 'preventive-maintenance':'Plan and track scheduled preventive maintenance.',
 'maintenance-orders':'Create and track maintenance work orders.',
 'breakdown-history':'Review equipment breakdown events and repairs.',
 downtime:'Record and review production equipment downtime.',
 oee:'Review equipment availability, performance and quality measures.',
 'employee-management':'Maintain employee records and employment status.',
 'departments-designations':'Maintain departments, reporting structure and designations.',
 attendance:'Record and review employee attendance.',
 shifts:'Assign employees to shifts, lines and work centres.',
 leave:'Submit and review employee leave records.',
 'salary-structure':'Maintain employee salary components and structures.',
 'payroll-processing':'Calculate and review employee payroll periods.',
 'payroll-history':'Review completed payroll runs and employee payments.',
 'overtime-bonus':'Record and review employee overtime and bonus amounts.',
 'skills-certifications':'Track employee skills, training and certifications.',
 'employee-reports':'Review workforce and employee reports.',
 accounts:'Review finance accounts and accounting records.',
 'supplier-payments':'Record and reconcile payments to suppliers.',
 'dealer-payments':'Review dealer payment records and balances.',
 expenses:'Record and review factory business expenses.',
 'import-costs':'Track import charges associated with inbound goods.',
 'payroll-accounting':'Review and post accounting entries from payroll.',
 'production-costing':'Review material and operational costs of production.',
 'financial-reports':'Review financial summaries and reports.',
 reports:'Generate and review operational reports.',
 analytics:'Explore operational trends and performance measures.',
 approvals:'Review approval requests available to your role.',
 notifications:'Review system notifications and preferences.',
 'user-management':'Maintain user accounts and access status.',
 'roles-permissions':'Configure roles and access permissions.',
 'audit-logs':'Review recorded user and system activity.',
 'system-settings':'Configure system-wide application settings.'
};
const make=(label:string,slug:string,icon:string,roles:readonly AppRole[],details:Pick<Seed,'short'|'description'|'plannedFeatures'>={}):Seed=>({label,slug,icon,roles,description:details.description||moduleDescriptions[slug]||`Review ${label.toLowerCase()} records and current status.`,...details});
const department=(label:string,slug:string,icon:string,seeds:readonly Seed[]):DepartmentMenu=>({label,slug,icon,modules:seeds.map(x=>({...x,route:`/${slug}/${x.slug}`,department:label,departmentSlug:slug}))});

export const DEPARTMENT_MENU:readonly DepartmentMenu[]=[
 department('Parts & Supply Chain','parts-supply-chain','pi-box',[
  // Parts Catalog is browse/search; Part Master is the central part record. Procurement is the purchasing workflow; Purchase Orders owns PO management.
  make('Parts Catalog','parts-catalog','pi-list',[...admins,'MANAGER','PURCHASE_OFFICER']),make('Part Master','part-master','pi-tag',[...admins,'MANAGER','PURCHASE_OFFICER','PROCUREMENT_MANAGER'],{description:'Create and maintain parts, technical specifications, compatibility and suppliers.',plannedFeatures:['Part code and name','Technical specification','Part category and unit of measurement','Supplier and purchase price','Active/inactive status']}),make('Supplier Management','suppliers','pi-truck',[...admins,'MANAGER','PURCHASE_OFFICER']),make('Purchase Requisitions','purchase-requisitions','pi-file-edit',[...admins,'MANAGER','PURCHASE_OFFICER'],{description:'Create and track requests to purchase parts and services.',plannedFeatures:['Purchase request and required quantity','Required date','Department and requester','Approval status','Convert approved request to purchase order']}),make('RFQ & Supplier Quotations','rfq-quotations','pi-comments',[...admins,'MANAGER','PURCHASE_OFFICER'],{short:'RFQ & Supplier Quotations',description:'Request, compare, and select supplier quotations.',plannedFeatures:['RFQ creation','Supplier selection','Quotation comparison','Price and delivery comparison','Convert selected quotation to PO']}),make('Procurement','procurement','pi-shopping-cart',[...admins,'MANAGER','PURCHASE_OFFICER']),make('Purchase Orders','purchase-orders','pi-file-edit',[...admins,'MANAGER','PURCHASE_OFFICER']),make('Shipment & Import','shipment-import','pi-send',[...admins,'MANAGER','PURCHASE_OFFICER']),make('Goods Receipt Notes (GRN)','grn','pi-inbox',[...admins,'MANAGER','PURCHASE_OFFICER'],{short:'GRN'}),make('Inventory','inventory','pi-warehouse',[...admins,'MANAGER','PURCHASE_OFFICER']),make('Stock Transactions','stock-transactions','pi-sort-alt',[...admins,'MANAGER','PURCHASE_OFFICER']),make('MRP','mrp','pi-cog',[...admins,'MANAGER','PURCHASE_OFFICER']),make('Stock Reports','stock-reports','pi-chart-bar',[...admins,'MANAGER','PURCHASE_OFFICER'])]),
 department('Engineering','engineering','pi-cog',[
  make('Vehicle Models','vehicle-models','pi-car',manager),make('Variants & Grades','variants-grades','pi-tags',manager,{description:'Configure vehicle variants and grades against their bills of materials.',plannedFeatures:['Corolla/Premio configuration','Grade-wise BOM']}),make('Vehicle Configuration','vehicle-configuration','pi-sliders-h',manager),make('Bill of Materials (BOM)','bom','pi-sitemap',manager,{short:'BOM'}),make('Manufacturing Routing','manufacturing-routing','pi-share-alt',manager),make('Engineering Changes','engineering-changes','pi-sync',manager),
  // Engineering Approvals stays inside the engineering change workflow; the central inbox is Insights & Admin > Approvals.
  make('Engineering Approvals','engineering-approvals','pi-check-square',manager)]),
 department('Production & Assembly','production-assembly','pi-wrench',[
  make('Production Plans','production-plans','pi-calendar',[...admins,'MANAGER','SUPERVISOR','OPERATOR']),make('Scheduling','scheduling','pi-clock',[...admins,'MANAGER','SUPERVISOR','OPERATOR']),make('Work Orders','work-orders','pi-clipboard',[...admins,'MANAGER','SUPERVISOR','OPERATOR']),make('Assembly Lines','assembly-lines','pi-sliders-h',[...admins,'MANAGER','SUPERVISOR','OPERATOR']),make('Work Stations','work-stations','pi-desktop',[...admins,'MANAGER','SUPERVISOR','OPERATOR']),make('Material Issue & Return','material-issue-return','pi-sync',[...admins,'MANAGER','SUPERVISOR','OPERATOR'],{description:'Issue work-order materials, record consumption, and return unused parts.',plannedFeatures:['Work order reference','Part issue and issued quantity','Consumed quantity','Return unused parts','Material variance']}),make('Assembly Execution','assembly-execution','pi-play',[...admins,'MANAGER','SUPERVISOR','OPERATOR']),make('Parts Consumption','parts-consumption','pi-box',[...admins,'MANAGER','SUPERVISOR','OPERATOR']),make('Production Tracking','production-tracking','pi-chart-line',[...admins,'MANAGER','SUPERVISOR','OPERATOR'])]),
 department('Quality','quality','pi-check-circle',[
  make('Inspection Plans','inspection-plans','pi-list',[...admins,'MANAGER','QUALITY_INSPECTOR']),make('Incoming Inspection','incoming-inspection','pi-download',[...admins,'MANAGER','QUALITY_INSPECTOR']),make('In-Process Inspection','in-process-inspection','pi-search',[...admins,'MANAGER','QUALITY_INSPECTOR']),make('Final Inspection','final-inspection','pi-check-square',[...admins,'MANAGER','QUALITY_INSPECTOR']),make('Defects','defects','pi-exclamation-triangle',[...admins,'MANAGER','QUALITY_INSPECTOR']),make('Non-Conformance Reports (NCR)','ncr','pi-flag',[...admins,'MANAGER','QUALITY_INSPECTOR'],{short:'NCR'}),make('Rework','rework','pi-replay',[...admins,'MANAGER','QUALITY_INSPECTOR'])]),
 department('Vehicle Management','vehicle-management','pi-car',[
  make('VIN Management','vin-management','pi-barcode',manager),make('Vehicle Genealogy','vehicle-genealogy','pi-share-alt',manager),make('Vehicle History','vehicle-history','pi-history',manager,{description:'View the complete lifecycle history of a vehicle by VIN.',plannedFeatures:['Full lifecycle events indexed by VIN']}),make('Finished Vehicles','finished-vehicles','pi-car',manager),make('Vehicle Yard','vehicle-yard','pi-map-marker',manager),make('Vehicle Allocation','vehicle-allocation','pi-check-square',manager),make('Dispatch','dispatch','pi-send',manager)]),
 department('Sales & Service','sales-service','pi-briefcase',[
  make('Customers','customers','pi-users',[...admins,'MANAGER','SALES_MANAGER']),make('Dealers','dealers','pi-building',[...admins,'MANAGER','SALES_MANAGER']),make('Vehicle Pricing','vehicle-pricing','pi-tag',[...admins,'MANAGER','SALES_MANAGER'],{description:'Set vehicle prices by model, grade, and dealer.',plannedFeatures:['Model-based pricing','Grade-based pricing','Dealer-specific pricing']}),make('Sales Orders','sales-orders','pi-file-edit',[...admins,'MANAGER','SALES_MANAGER']),
  // Sales & Dealer Payments is the entry point for transactions; Finance's Dealer Payments is the accounting view, never a second entry point for the same payment.
  make('Sales & Dealer Payments','payments','pi-wallet',[...admins,'MANAGER','SALES_MANAGER'],{short:'Sales & Dealer Payments'}),make('Delivery','delivery','pi-truck',[...admins,'MANAGER','SALES_MANAGER']),make('Warranty','warranty','pi-shield',[...admins,'MANAGER','SALES_MANAGER']),make('Service History','service-history','pi-history',[...admins,'MANAGER','SALES_MANAGER'])]),
 department('Maintenance','maintenance','pi-cog',[
  make('Assets & Equipment','assets-equipment','pi-box',manager),make('Preventive Maintenance','preventive-maintenance','pi-calendar',manager),make('Maintenance Orders','maintenance-orders','pi-clipboard',manager),make('Breakdown History','breakdown-history','pi-history',manager),make('Downtime','downtime','pi-clock',manager),make('Overall Equipment Effectiveness (OEE)','oee','pi-chart-line',manager,{short:'OEE'})]),
 department('HR & Staff','hr-staff','pi-id-card',[
  make('Employee Management','employee-management','pi-users',[...admins,'MANAGER','HR_MANAGER']),make('Organization Structure','departments-designations','pi-sitemap',[...admins,'MANAGER','HR_MANAGER']),make('Attendance','attendance','pi-calendar',[...admins,'MANAGER','HR_MANAGER']),make('Shifts','shifts','pi-clock',[...admins,'MANAGER','HR_MANAGER']),make('Leave','leave','pi-calendar-times',[...admins,'MANAGER','HR_MANAGER']),make('Salary Structure','salary-structure','pi-money-bill',[...admins,'MANAGER','HR_MANAGER']),
  // Payroll Processing calculates payroll; Payroll Accounting posts the resulting entries.
  make('Payroll Processing','payroll-processing','pi-calculator',[...admins,'MANAGER','HR_MANAGER']),make('Payroll History','payroll-history','pi-history',[...admins,'MANAGER','HR_MANAGER']),make('Overtime & Bonus','overtime-bonus','pi-plus-circle',[...admins,'MANAGER','HR_MANAGER']),make('Skills & Certifications','skills-certifications','pi-verified',[...admins,'MANAGER','HR_MANAGER']),make('Employee Reports','employee-reports','pi-chart-bar',[...admins,'MANAGER','HR_MANAGER'])]),
 department('Finance & Accounts','finance-accounts','pi-wallet',[
  make('Accounts','accounts','pi-book',[...admins,'MANAGER','FINANCE_MANAGER']),make('Supplier Payments','supplier-payments','pi-credit-card',[...admins,'MANAGER','FINANCE_MANAGER']),make('Dealer Payments','dealer-payments','pi-money-bill',[...admins,'MANAGER','FINANCE_MANAGER']),make('Expenses','expenses','pi-receipt',[...admins,'MANAGER','FINANCE_MANAGER']),make('Import Costs','import-costs','pi-globe',[...admins,'MANAGER','FINANCE_MANAGER']),make('Payroll Accounting','payroll-accounting','pi-calculator',[...admins,'MANAGER','FINANCE_MANAGER']),make('Production Costing','production-costing','pi-chart-pie',[...admins,'MANAGER','FINANCE_MANAGER']),make('Financial Reports','financial-reports','pi-file-pdf',[...admins,'MANAGER','FINANCE_MANAGER'])]),
 department('Insights & Admin','insights-admin','pi-chart-bar',[
  make('Reports','reports','pi-file-pdf',[...admins,'MANAGER','VIEWER']),make('Analytics','analytics','pi-chart-line',[...admins,'MANAGER','VIEWER']),
  // This is the central approval inbox; Engineering Approvals remains in its workflow.
  make('Approvals','approvals','pi-check-square',[...admins,'MANAGER']),make('Notifications','notifications','pi-bell',[...admins,'MANAGER','VIEWER']),make('User Management','user-management','pi-users',admins),make('Roles & Permissions','roles-permissions','pi-lock',admins),make('Audit Logs','audit-logs','pi-history',[...admins,'MANAGER']),make('System Settings','system-settings','pi-sliders-h',admins)])
];
export const WORKSPACE_ITEM:ModuleMenuItem={label:'Factory Overview',slug:'dashboard',icon:'pi-chart-bar',route:'/dashboard',department:'Workspace',departmentSlug:'workspace',roles:[...admins,'MANAGER','SUPERVISOR','QUALITY_INSPECTOR','VIEWER']};
export const ALL_MODULES:readonly ModuleMenuItem[]=DEPARTMENT_MENU.flatMap(d=>d.modules);
export const LEGACY_BASE_PATHS:readonly string[]=['supply-chain','engineering','production','quality','maintenance','workforce','reports','approval-queues','master-data/organizations','sales-payments','finished-vehicles','vin-traceability','audit-log','vehicle-config','scheduling','master-data/vehicle-models','master-data/factories'];

