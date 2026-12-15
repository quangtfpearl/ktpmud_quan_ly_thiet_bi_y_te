import type { RepairRecord } from '../../lib/types';
import { date, money, repairStatuses } from '../../lib/format';

export function RepairAttempt({ attempt }: { attempt: RepairRecord }) {
  const result = attempt.resultStatus === 'PHUC_HOI' ? 'Đã phục hồi' : attempt.resultStatus === 'CHUA_PHUC_HOI' ? 'Chưa phục hồi' : 'Đang thực hiện';
  return <div className="repair-result">
    <strong>{result}</strong><p>{attempt.repairDetails}</p>
    <small>Kỹ thuật viên #{attempt.performedByUserId} · Tiếp nhận lúc {date(attempt.startDate)}</small>
    {attempt.completedDate && <small>Ghi kết quả lúc {date(attempt.completedDate)} · Chi phí {money(attempt.repairCost)}</small>}
    {attempt.nextStep && <small>{repairStatuses[attempt.nextStep]}{attempt.followUpDate && ' · Hẹn '+date(attempt.followUpDate)}</small>}
    {attempt.reviewResult && <><p>Nghiệm thu {attempt.reviewResult === 'DAT' ? 'đạt' : 'không đạt'} · {attempt.reviewNote}</p>
      <small>Người nghiệm thu #{attempt.reviewedByUserId} · {date(attempt.reviewedAt)}</small></>}
    {attempt.receivedAt && <small>Khoa nhận lại máy · Người nhận #{attempt.receivedByUserId} · {date(attempt.receivedAt)}</small>}
  </div>;
}
