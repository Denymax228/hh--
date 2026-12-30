const apiBase = import.meta.env.VITE_API_BASE_URL ?? "http://127.0.0.1:8081";
const requestTimeoutMs = 15_000;

let accessTokenGetter: () => Promise<string | undefined> = async () => undefined;

export function setAccessTokenGetter(getter: () => Promise<string | undefined>) {
  accessTokenGetter = getter;
}

export class ApiError extends Error {
  readonly status: number;
  readonly detail?: string;

  constructor(status: number, detail?: string) {
    super(detail ?? `Request failed with status ${status}`);
    this.name = "ApiError";
    this.status = status;
    this.detail = detail;
  }
}

export function apiErrorMessage(error: unknown, fallback: string) {
  if (!(error instanceof ApiError)) {
    return fallback;
  }
  if (error.status === 0) {
    return error.detail ?? "Нет соединения с сервером. Проверьте интернет и попробуйте ещё раз.";
  }
  if (error.status === 401) {
    return "Сессия закончилась. Войдите ещё раз, чтобы продолжить.";
  }
  if (error.status === 403) {
    return "Недостаточно прав для этого действия. Вернитесь назад или откройте каталог.";
  }
  if (error.status === 404) {
    return "Ничего не найдено. Проверьте ссылку или вернитесь назад.";
  }
  if (error.status === 409) {
    return "Такие данные уже есть. Измените их и отправьте ещё раз.";
  }
  if (error.status === 429) {
    return "Слишком много запросов. Подождите немного и попробуйте ещё раз.";
  }
  if (error.status === 400) {
    return safeUserDetail(error.detail) ?? "Проверьте поля и отправьте форму ещё раз.";
  }
  if (error.status >= 500) {
    return "Сервис временно недоступен. Попробуйте ещё раз чуть позже.";
  }
  return fallback;
}

export async function apiGet<T>(path: string, signal?: AbortSignal): Promise<T> {
  return request<T>("GET", path, undefined, signal);
}

export async function apiSend<T>(
  method: "POST" | "PATCH" | "DELETE",
  path: string,
  body?: unknown,
  signal?: AbortSignal,
): Promise<T> {
  return request<T>(method, path, body, signal);
}

async function request<T>(method: string, path: string, body?: unknown, signal?: AbortSignal): Promise<T> {
  const headers = new Headers();
  if (body !== undefined) {
    headers.set("Content-Type", "application/json");
  }
  try {
    const token = await accessTokenGetter();
    if (token) {
      headers.set("Authorization", `Bearer ${token}`);
    }
  } catch {
    // A public request still goes out when the session cannot be refreshed.
  }

  let response: Response;
  try {
    response = await fetch(`${apiBase}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: withTimeout(signal),
    });
  } catch (caught: unknown) {
    if (signal?.aborted) {
      throw caught;
    }
    if (isAbortError(caught)) {
      throw new ApiError(0, "Сервер не ответил вовремя. Попробуйте ещё раз.");
    }
    throw new ApiError(0, "Нет соединения с сервером. Проверьте интернет и попробуйте ещё раз.");
  }

  if (!response.ok) {
    throw await toError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  try {
    return (await response.json()) as T;
  } catch {
    throw new ApiError(response.status, "Не удалось получить данные. Попробуйте ещё раз.");
  }
}

async function toError(response: Response) {
  try {
    const body = (await response.json()) as {
      detail?: unknown;
      errors?: unknown;
    };
    const fieldErrors = fieldErrorText(body.errors);
    const detail = typeof body.detail === "string" ? body.detail : undefined;
    return new ApiError(response.status, fieldErrors ?? detail);
  } catch {
    return new ApiError(response.status);
  }
}

function withTimeout(signal?: AbortSignal) {
  const timeout = AbortSignal.timeout(requestTimeoutMs);
  return signal ? AbortSignal.any([signal, timeout]) : timeout;
}

function isAbortError(error: unknown) {
  return error instanceof DOMException && error.name === "AbortError";
}

function fieldErrorText(errors: unknown) {
  if (!errors || typeof errors !== "object") {
    return undefined;
  }
  const messages = Object.values(errors as Record<string, unknown>)
    .flatMap((value) => (Array.isArray(value) ? value : [value]))
    .filter((value): value is string => typeof value === "string")
    .map((value) => value.trim())
    .filter(Boolean);
  return messages.length > 0 ? messages.join(" ") : undefined;
}

function safeUserDetail(detail?: string) {
  const text = detail?.trim();
  if (!text || text.length > 300) {
    return undefined;
  }
  return /[А-Яа-яЁё]/.test(text) ? text : undefined;
}
