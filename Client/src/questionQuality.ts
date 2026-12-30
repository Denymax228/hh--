const ruRows = ["йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"];
const enRows = ["qwertyuiop", "asdfghjkl", "zxcvbnm"];

export function isUsableQuestionText(raw: string) {
  const text = raw.trim().replace(/\s+/g, " ");
  if (text.length < 2 || text.length > 2000) {
    return false;
  }
  const letters = text.match(/\p{L}/gu) ?? [];
  if (letters.length < 2) {
    return false;
  }
  const tokens = text.split(/[^\p{L}\p{N}+#._-]+/u).filter(Boolean);
  if (tokens.length === 0) {
    return false;
  }
  return tokens.every((token) => !isSmashToken(token));
}

function isSmashToken(token: string) {
  if (token.length < 8) {
    return false;
  }
  if (isTechnicalToken(token)) {
    return false;
  }
  const value = token.toLowerCase();
  const unique = new Set(value).size;
  if (value.length >= 10 && unique / value.length <= 0.5) {
    return true;
  }
  return keyboardWalkRatio(value) >= 0.75;
}

function isTechnicalToken(token: string) {
  return /[A-Z].*[a-z]|[a-z].*[A-Z]/.test(token) || /[+#.]/.test(token) || /^[A-Z]{2,6}$/.test(token);
}

function keyboardWalkRatio(token: string) {
  const rows = /\p{Script=Cyrillic}/u.test(token) ? ruRows : enRows;
  let adjacent = 0;
  let pairs = 0;
  for (let index = 1; index < token.length; index += 1) {
    const left = keyPosition(rows, token[index - 1] ?? "");
    const right = keyPosition(rows, token[index] ?? "");
    if (!left || !right) {
      continue;
    }
    pairs += 1;
    if (Math.abs(left[0] - right[0]) <= 1 && Math.abs(left[1] - right[1]) <= 1) {
      adjacent += 1;
    }
  }
  return pairs === 0 ? 0 : adjacent / pairs;
}

function keyPosition(rows: string[], char: string): [number, number] | null {
  for (let row = 0; row < rows.length; row += 1) {
    const column = rows[row]?.indexOf(char) ?? -1;
    if (column >= 0) {
      return [row, column];
    }
  }
  return null;
}
