import axios from "axios";
import { API_BASE_URL } from "./ApiConfig";

const api = axios.create({
    baseURL: API_BASE_URL,
    withCredentials: true,
});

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

export function getReviewApplications() {
    return api.get("/admissions/review");
}

export function getReviewDocuments(applicationId) {
    return api.get(`/admissions/review/${applicationId}/documents`);
}

export function downloadReviewDocument(applicationId, documentId) {
    return api.get(
        `/admissions/review/${applicationId}/documents/${documentId}`,
        { responseType: "blob" }
    );
}
export async function decideAdmission(applicationId, status) {
    const { data } = await api.get("/auth/csrf");

    return api.post(
        `/admissions/review/${applicationId}/decision`,
        { status },
        {
            headers: { "X-CSRF-TOKEN": data.token },
        }
    );
}
export function getStudentRemarks(applicationId) {
    return api.get(`/admissions/mine/${applicationId}/remarks`);
}

export function getTeacherRemarks(applicationId) {
    return api.get(`/admissions/review/${applicationId}/remarks`);
}

export async function addTeacherRemark(applicationId, comment) {
    const { data } = await api.get("/auth/csrf");

    return api.post(
        `/admissions/review/${applicationId}/remarks`,
        { comment },
        {
            headers: { "X-CSRF-TOKEN": data.token },
        }
    );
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
