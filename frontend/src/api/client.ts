export interface Greenhouse {
  greenhouseId: number;
  greenhouseName: string | null;
  greenhouseType: string | null;
  coverType: string | null;
  mediumType: string | null;
  buildingCount: number | null;
  registeredArea: number | null;
  greenhouseImageUrl: string | null;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
  totalPages: number;
}

export type Filters = {
  greenhouseName: string;
  greenhouseType: string;
  coverType: string;
  mediumType: string;
};

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export async function login(username: string, password: string): Promise<string> {
  const response = await fetch("/api/auth/login", {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "application/json" },
    body: JSON.stringify({ username, password }),
  });
  if (response.status === 401) throw new ApiError(401, "아이디와 비밀번호를 확인해 주세요.");
  if (!response.ok)
    throw new ApiError(response.status, "로그인하지 못했습니다. 잠시 후 다시 시도해 주세요.");
  const token = response.headers.get("Authorization");
  if (!token?.startsWith("Bearer ")) throw new Error("로그인 응답을 확인할 수 없습니다.");
  return token;
}

async function get<T>(path: string, token: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(path, {
    headers: { Accept: "application/json", Authorization: token },
    signal,
  });
  if (!response.ok)
    throw new ApiError(response.status, "온실 정보를 불러오지 못했습니다. 다시 시도해 주세요.");
  return response.json() as Promise<T>;
}

export function getGreenhouses(
  token: string,
  filters: Filters,
  page: number,
  signal?: AbortSignal,
) {
  const params = new URLSearchParams({ page: String(page) });
  Object.entries(filters).forEach(([key, value]) => {
    if (value) params.set(key, value);
  });
  return get<PageResponse<Greenhouse>>(`/api/greenhouses/page?${params}`, token, signal);
}

export function getFilterOptions(token: string, signal?: AbortSignal) {
  return get<Greenhouse[]>("/api/greenhouses", token, signal);
}
