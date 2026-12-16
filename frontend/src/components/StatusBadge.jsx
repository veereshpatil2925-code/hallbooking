const LABELS = {
  PENDING: ['Waiting for approval', 'wait'],
  APPROVED: ['Approved', 'good'],
  REJECTED: ['Rejected', 'bad'],
  CANCELLED: ['Cancelled', 'bad'],
  UNPAID: ['Not paid', 'wait'],
  PAID: ['Paid', 'good'],
  PAY_AT_VENUE: ['Pay at venue', 'wait'],
  REFUNDED: ['Refunded', 'info'],
  PARTLY_REFUNDED: ['Partly refunded', 'info'],
  NO_REFUND: ['No refund', 'bad'],
};

export default function StatusBadge({ value }) {
  const [text, tone] = LABELS[value] || [value, 'info'];
  return <span className={`badge ${tone}`}>{text}</span>;
}
