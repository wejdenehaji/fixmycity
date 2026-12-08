export const CATEGORIES = {
  ELECTRICITY: { label: 'Electricity', hint: 'Power cuts, damaged lines, transformers' },
  WATER: { label: 'Water', hint: 'No water, low pressure, leaks and burst mains' },
  INTERNET: { label: 'Internet', hint: 'ADSL, fibre and home connection outages' },
  TELECOM: { label: 'Mobile & telecom', hint: 'Mobile coverage and voice or data failures' },
  MUNICIPAL: { label: 'Municipal', hint: 'Roads, pavements, lighting, waste collection' },
};

export const STATUSES = {
  REPORTED: { label: 'Reported', color: '#5b6670' },
  UNDER_VERIFICATION: { label: 'Under verification', color: '#8a6200' },
  COMMUNITY_CONFIRMED: { label: 'Confirmed by neighbours', color: '#0f6f66' },
  SENT_TO_ORGANIZATION: { label: 'Sent to organization', color: '#1d4e89' },
  ACKNOWLEDGED: { label: 'Acknowledged', color: '#2a3f9c' },
  IN_PROGRESS: { label: 'Work in progress', color: '#b4531a' },
  RESOLVED: { label: 'Resolved', color: '#2f7d32' },
  REOPENED: { label: 'Reopened', color: '#a12c2c' },
};

export const OPEN_STATUSES = Object.keys(STATUSES).filter((s) => s !== 'RESOLVED');
