import axios from "axios";
import { API_BASE_URL } from "./ApiConfig";

const auth = axios.create({
    baseURL: `${API_BASE_URL}/auth`,
    withCredentials: true,
});

async function postWithCsrf(path, body) {
    const { data } = await auth.get("/csrf");

    return auth.post(path, body, {
        headers: { "X-CSRF-TOKEN": data.token },
    });
}

export function registerStudent(email, password) {
    return postWithCsrf("/register", { email, password });
}

export function loginStudent(email, password) {
    return postWithCsrf("/login", new URLSearchParams({ email, password }));
}

export function getCurrentStudent() {
    return auth.get("/me");
}

export function logoutStudent() {
    return postWithCsrf("/logout");
}
