const apiBase = import.meta.env.VITE_API_BASE_URL ?? "http://127.0.0.1:8081";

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
  if (error.status === 401) {
    return "Войдите, чтобы продолжить.";
  }
  if (error.status === 403) {
    return "Недостаточно прав для этого действия.";
  }
  if (error.status === 404) {
    return "Запись не найдена.";
  }
  if (error.status === 409) {
    return "Такие данные уже заняты.";
  }
  if (error.status === 400) {
    return "Проверьте поля и отправьте форму ещё раз.";
  }
  return fallback;
}

export async function apiGet<T>(path: string, signal?: AbortSignal): Promise<T> {
  return request<T>("GET", path, undefined, signal);
}

export async function apiSend<T>(method: "POST" | "PATCH", path: string, body: unknown): Promise<T> {
  return request<T>(method, path, body);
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
  const response = await fetch(`${apiBase}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
    signal,
  });
  if (!response.ok) {
    throw await toError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

async function toError(response: Response) {
  try {
    const body = (await response.json()) as { detail?: unknown };
    return new ApiError(response.status, typeof body.detail === "string" ? body.detail : undefined);
  } catch {
    return new ApiError(response.status);
  }
}
