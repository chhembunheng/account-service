import { parse } from "lossless-json"

const accountsPath = "/api/v1/accounts"
export const pageSize = 8

export type Account = {
  id: string
  accountNumber?: string
  balance?: string
  status?: "ACTIVE" | "FROZEN" | "CLOSED"
}

export type Transaction = {
  id: string
  accountId: string
  type: "DEPOSIT" | "WITHDRAWAL"
  amount: string
  balanceAfter: string
  createdAt: string
}

export type Movement = "deposit" | "withdraw"

async function request<T>(path: string, token: string, body?: string): Promise<T> {
  let response: Response
  try {
    response = await fetch(path, {
      method: body === undefined ? "GET" : "POST",
      headers: {
        Accept: "application/json",
        Authorization: `Bearer ${token}`,
        ...(body === undefined ? {} : { "Content-Type": "application/json" }),
      },
      body,
      redirect: "error",
      cache: "no-store",
      signal: AbortSignal.timeout(12_000),
    })
  } catch {
    throw new Error(body === undefined
      ? "The account service could not be reached. Check the connection and try again."
      : "The service did not confirm the request. Check the account or its history before submitting again.")
  }

  if (response.status === 401) {
    throw new Error("The access token was rejected. Set a valid access token under API access.")
  }

  if (response.status === 403) {
    throw new Error("This access token does not have permission to perform the request.")
  }

  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(
      response.status >= 500 && body !== undefined
        ? "The service did not confirm the request. Check the account or its history before submitting again."
        : problem?.detail || `The account service returned an error (${response.status}).`,
    )
  }

  try {
    // Keep decimal digits from the API before they can be rounded by JavaScript.
    return parse(await response.text(), null, { parseNumber: (value) => value }) as T
  } catch {
    throw new Error(body === undefined
      ? "The account service returned an unexpected response."
      : "The service returned an unexpected response. Check the account or its history before submitting again.")
  }
}

export async function checkHealth(signal: AbortSignal) {
  const response = await fetch(`${accountsPath}/health`, { signal, cache: "no-store" })
  return response.ok && (await response.text()).trim() === "Account service is running!"
}

export function openAccount(token: string, accountNumber: string) {
  return request<Account>(accountsPath, token, JSON.stringify({ accountNumber }))
}

export function getHistory(token: string, accountId: string, page: number) {
  return request<Transaction[]>(
    `${accountsPath}/${encodeURIComponent(accountId)}/transactions?page=${page}&size=${pageSize}`,
    token,
  )
}

export function moveFunds(token: string, accountId: string, movement: Movement, amount: string) {
  const endpoint = movement === "deposit" ? "deposits" : "withdrawals"
  return request<Transaction>(
    `${accountsPath}/${encodeURIComponent(accountId)}/${endpoint}`,
    token,
    `{"amount":${normalizeAmount(amount)}}`,
  )
}

function normalizeAmount(value: string) {
  if (!/^\d+(?:\.\d{1,2})?$/.test(value)) {
    throw new Error("Enter a positive amount with up to two decimal places.")
  }

  const [whole, fraction = ""] = value.split(".")
  const integer = whole.replace(/^0+(?=\d)/, "")
  if (integer.length > 17 || !/[1-9]/.test(integer + fraction)) {
    throw new Error("Enter a positive amount with no more than 17 digits before the decimal point.")
  }

  return `${integer}.${fraction.padEnd(2, "0")}`
}

const integerFormat = new Intl.NumberFormat("en", { maximumFractionDigits: 0 })

export function formatAmount(value: string) {
  const [whole, fraction = ""] = value.split(".")
  return `${integerFormat.format(BigInt(whole))}.${fraction.padEnd(2, "0")}`
}
