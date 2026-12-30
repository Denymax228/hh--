export function mentionCount(count: number) {
  return `${formatNumber(count)} ${plural(count, "упоминание", "упоминания", "упоминаний")}`;
}

export function questionCount(count: number) {
  return `${formatNumber(count)} ${plural(count, "вопрос", "вопроса", "вопросов")}`;
}

export function timesCount(count: number) {
  return `${formatNumber(count)} ${plural(count, "раз", "раза", "раз")}`;
}

export function formatNumber(count: number) {
  return new Intl.NumberFormat("ru-RU").format(count);
}

export function formatIsoDate(value: string) {
  const date = parseIsoDate(value);
  if (!date) {
    return value;
  }
  return new Intl.DateTimeFormat("ru-RU").format(date);
}

export function isIsoDate(value: string | null | undefined): value is string {
  return Boolean(value && parseIsoDate(value));
}

export function parseIsoDate(value: string) {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (!match) {
    return null;
  }
  const year = Number(match[1]);
  const month = Number(match[2]);
  const day = Number(match[3]);
  const date = new Date(year, month - 1, day);
  if (date.getFullYear() !== year || date.getMonth() !== month - 1 || date.getDate() !== day) {
    return null;
  }
  return date;
}

function plural(count: number, one: string, few: string, many: string) {
  const mod10 = count % 10;
  const mod100 = count % 100;
  if (mod10 === 1 && mod100 !== 11) {
    return one;
  }
  if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
    return few;
  }
  return many;
}
