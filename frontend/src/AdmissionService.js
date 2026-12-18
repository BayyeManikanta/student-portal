import axios from "axios";
import { API_BASE_URL } from "./ApiConfig";

const api = axios.create({
    baseURL: API_BASE_URL,
    withCredentials: true,
});

export function getAutomatedReview(id) {
    return api.get(`/admissions/mine/${id}/automated-review`);
}

export function getReviewConfiguration() {
    return api.get("/admissions/review-configuration");
}

export function getApplicationDetails(id) {
    return api.get(`/admissions/mine/${id}/details`);
}

export async function resubmitApplication(id, application) {
    const { data } = await api.get("/auth/csrf");
    return api.post(`/admissions/mine/${id}/resubmit`, application, {
        headers: { "X-CSRF-TOKEN": data.token },
    });
}

export async function requestAutomatedReview(id) {
    const { data } = await api.get("/auth/csrf");
    return api.post(`/admissions/mine/${id}/automated-review`, {}, {
        headers: { "X-CSRF-TOKEN": data.token },
    });
}

export async function submitAdmission(application) {
    const { data } = await api.get("/auth/csrf");

    return api.post("/admissions", application, {
        headers: { "X-CSRF-TOKEN": data.token },
    });
}

export function getMyApplications() {
    return api.get("/admissions/mine");
}

export async function uploadAdmissionDocument(
    applicationId,
    file,
    documentType = "CLASS_10_MARKS_MEMO"
) {
    const { data } = await api.get("/auth/csrf");

    const body = new FormData();
    body.append("file", file);
    body.append("documentType", documentType);

    return api.post(`/admissions/${applicationId}/documents`, body, {
        headers: { "X-CSRF-TOKEN": data.token },
    });
}

export function getStudentRemarks(applicationId) {
    return api.get(`/admissions/mine/${applicationId}/remarks`);
}

export async function replaceAdmissionDocument(
    applicationId,
    documentType,
    file
) {
    const { data } = await api.get("/auth/csrf");

    const body = new FormData();
    body.append("documentType", documentType);
    body.append("file", file);

    return api.post(
        `/admissions/${applicationId}/documents/replace`,
        body,
        {
            headers: { "X-CSRF-TOKEN": data.token },
        }
    );
}
