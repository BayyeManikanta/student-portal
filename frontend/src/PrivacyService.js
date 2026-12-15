import axios from "axios";
import { API_BASE_URL } from "./ApiConfig";

const api = axios.create({
    baseURL: API_BASE_URL,
    withCredentials: true,
});

export function getMyPrivacyRequests() {
    return api.get("/api/privacy/requests/mine");
}

export async function submitPrivacyRequest(requestType, details) {
    const { data } = await api.get("/auth/csrf");

    return api.post(
        "/api/privacy/requests",
        { requestType, details },
        {
            headers: {
                "X-CSRF-TOKEN": data.token,
            },
        }
    );
}
export function getPrivacyAdminRequests(page = 0) {
    return api.get("/api/privacy/admin/requests", {
        params: { page },
    });
}

export async function reviewPrivacyRequest(
    requestId,
    status,
    responseMessage
) {
    const { data } = await api.get("/auth/csrf");

    return api.post(
        `/api/privacy/admin/requests/${requestId}/review`,
        { status, responseMessage },
        {
            headers: {
                "X-CSRF-TOKEN": data.token,
            },
        }
    );
}