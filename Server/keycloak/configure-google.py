import json
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

REALM = "interviewpulse"
BASE = "http://127.0.0.1:8080"
USERNAME_PATTERN = r"[^\p{IsLatin}\p{IsDigit}._\-@ ]"
GOOGLE_FLOW = "google first login"


def load_env(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        stripped = line.strip()
        if not stripped or stripped.startswith("#") or "=" not in stripped:
            continue
        key, value = stripped.split("=", 1)
        values[key.strip()] = value.strip()
    return values


def request(method: str, url: str, token: str | None = None, body: object | None = None):
    data = None if body is None else json.dumps(body).encode("utf-8")
    headers = {"Accept": "application/json"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            raw = response.read()
            return response.status, json.loads(raw.decode("utf-8")) if raw else None
    except urllib.error.HTTPError as error:
        raw = error.read().decode("utf-8", "replace")
        return error.code, raw


def fail(message: str) -> None:
    print(message, file=sys.stderr)
    sys.exit(1)


def main() -> None:
    env_path = Path(__file__).resolve().parents[1] / ".env"
    env = load_env(env_path)
    client_id = env.get("GOOGLE_CLIENT_ID", "")
    client_secret = env.get("GOOGLE_CLIENT_SECRET", "")
    if not client_id or not client_secret:
        print("GOOGLE_CLIENT_ID or GOOGLE_CLIENT_SECRET is missing in Server/.env. Google sign-in was not configured.")
        return

    form = urllib.parse.urlencode(
        {
            "client_id": "admin-cli",
            "grant_type": "password",
            "username": "admin",
            "password": "admin",
        }
    ).encode("utf-8")
    token_request = urllib.request.Request(
        f"{BASE}/realms/master/protocol/openid-connect/token",
        data=form,
        headers={"Content-Type": "application/x-www-form-urlencoded", "Accept": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(token_request, timeout=15) as response:
            token = json.loads(response.read().decode("utf-8"))["access_token"]
    except urllib.error.HTTPError as error:
        fail(f"Keycloak admin login failed with status {error.code}.")
    except (urllib.error.URLError, TimeoutError, KeyError) as error:
        fail(f"Keycloak admin login failed: {error.__class__.__name__}.")

    status, flows = request("GET", f"{BASE}/admin/realms/{REALM}/authentication/flows", token)
    if status != 200 or not isinstance(flows, list):
        fail(f"Reading authentication flows failed with status {status}.")
    if not any(item.get("alias") == GOOGLE_FLOW for item in flows if isinstance(item, dict)):
        status, _ = request(
            "POST",
            f"{BASE}/admin/realms/{REALM}/authentication/flows/{urllib.parse.quote('first broker login')}/copy",
            token,
            {"newName": GOOGLE_FLOW},
        )
        if status not in (201, 204):
            fail(f"Copying the first-broker login flow failed with status {status}.")
    status, executions = request(
        "GET",
        f"{BASE}/admin/realms/{REALM}/authentication/flows/{urllib.parse.quote(GOOGLE_FLOW)}/executions",
        token,
    )
    if status != 200 or not isinstance(executions, list):
        fail(f"Reading the Google login flow failed with status {status}.")
    for execution in executions:
        if execution.get("providerId") == "idp-review-profile" and execution.get("requirement") != "DISABLED":
            execution["requirement"] = "DISABLED"
            status, _ = request(
                "PUT",
                f"{BASE}/admin/realms/{REALM}/authentication/flows/{urllib.parse.quote(GOOGLE_FLOW)}/executions",
                token,
                execution,
            )
            if status not in (200, 202, 204):
                fail(f"Disabling the Google profile review failed with status {status}.")

    provider = {
        "alias": "google",
        "displayName": "Google",
        "providerId": "google",
        "enabled": True,
        "trustEmail": True,
        "storeToken": False,
        "addReadTokenRoleOnCreate": False,
        "authenticateByDefault": False,
        "linkOnly": False,
        "hideOnLogin": False,
        "updateProfileFirstLoginMode": "off",
        "firstBrokerLoginFlowAlias": GOOGLE_FLOW,
        "config": {
            "clientId": client_id,
            "clientSecret": client_secret,
            "defaultScope": "openid email profile",
            "syncMode": "IMPORT",
            "useJwksUrl": "true",
            "disableUserInfo": "false",
        },
    }
    status, existing = request("GET", f"{BASE}/admin/realms/{REALM}/identity-provider/instances/google", token)
    if status == 200 and isinstance(existing, dict):
        provider["internalId"] = existing.get("internalId")
        status, _ = request("PUT", f"{BASE}/admin/realms/{REALM}/identity-provider/instances/google", token, provider)
        if status not in (200, 204):
            fail(f"Updating the Google identity provider failed with status {status}.")
    elif status == 404:
        status, _ = request("POST", f"{BASE}/admin/realms/{REALM}/identity-provider/instances", token, provider)
        if status not in (201, 204):
            fail(f"Creating the Google identity provider failed with status {status}.")
    else:
        fail(f"Reading the Google identity provider failed with status {status}.")

    status, mappers = request("GET", f"{BASE}/admin/realms/{REALM}/identity-provider/instances/google/mappers", token)
    if status != 200 or not isinstance(mappers, list):
        fail(f"Reading Google identity provider mappers failed with status {status}.")
    names = {item.get("name") for item in mappers if isinstance(item, dict)}
    wanted = [
        {
            "name": "google-username",
            "identityProviderAlias": "google",
            "identityProviderMapper": "oidc-username-idp-mapper",
            "config": {"template": "${CLAIM.email}", "syncMode": "INHERIT"},
        },
        {
            "name": "google-email",
            "identityProviderAlias": "google",
            "identityProviderMapper": "oidc-user-attribute-idp-mapper",
            "config": {"claim": "email", "user.attribute": "email", "syncMode": "INHERIT"},
        },
        {
            "name": "google-user-role",
            "identityProviderAlias": "google",
            "identityProviderMapper": "oidc-hardcoded-role-idp-mapper",
            "config": {"role": "USER", "syncMode": "INHERIT"},
        },
    ]
    for mapper in wanted:
        if mapper["name"] in names:
            continue
        status, _ = request(
            "POST",
            f"{BASE}/admin/realms/{REALM}/identity-provider/instances/google/mappers",
            token,
            mapper,
        )
        if status not in (201, 204):
            fail(f"Creating mapper {mapper['name']} failed with status {status}.")

    status, profile = request("GET", f"{BASE}/admin/realms/{REALM}/users/profile", token)
    if status != 200 or not isinstance(profile, dict):
        fail(f"Reading the user profile failed with status {status}.")
    for attribute in profile.get("attributes", []):
        if attribute.get("name") != "username":
            continue
        validations = attribute.setdefault("validations", {})
        rule = validations.setdefault("username-prohibited-characters", {})
        rule["regex-pattern"] = USERNAME_PATTERN
    status, _ = request("PUT", f"{BASE}/admin/realms/{REALM}/users/profile", token, profile)
    if status not in (200, 204):
        fail(f"Updating the user profile failed with status {status}.")

    print("Google sign-in is configured.")


if __name__ == "__main__":
    main()
