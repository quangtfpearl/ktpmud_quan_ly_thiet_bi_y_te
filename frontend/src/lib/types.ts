export type User = { id: number; username: string; displayName?: string; roles: string[]; permissions: string[] };
export type Page<T> = { items: T[]; page: number; size: number; totalItems: number; totalPages: number };
export type Named = { id: number; name: string; code?: string };
export type Catalogs = { deviceTypes: Named[]; units: Named[]; providers: Named[];projects:Named[] };
export type Equipment = {
  id: number; code: string; title: string; departmentId: number; departmentName: string;
  deviceId: number; deviceName: string; status: string; version: number;
  model?: string | null; serial?: string | null; manufacturer?: string | null; origin?: string | null;
  assetType?: string | null; qrCode?: string | null; riskLevel?: string | null;
  unitId?: number | null; providerId?: number | null; projectId?: number | null;
  importPrice?: number | null; firstValue?: number | null; presentValue?: number | null;
};
export type Repair = { id: number; equipmentId: number; equipmentCode: string; equipmentTitle: string;
  requestedByUserId: number; issueDescription: string; priority: string; status: string; version: number;
  requestDate: string; repairs?: RepairRecord[] };
export type RepairRecord = { id: number; repairRequestId: number; repairCost: number | null;
  repairDetails: string | null; performedByUserId: number; resultStatus: string | null;
  startDate: string; completedDate: string | null };
export type History = { requests: Repair[]; repairs: RepairRecord[] };
