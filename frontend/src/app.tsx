import { useEffect, useState, type FormEvent } from "react"
import {
  ArrowDownLeft, ArrowUpRight, Check, CircleAlert,
  Clipboard, KeyRound, Landmark, LayoutGrid, List, LoaderCircle, Plus,
  RefreshCw, Search, Wallet,
} from "lucide-react"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import {
  Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle,
} from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import {
  Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
} from "@/components/ui/table"
import {
  checkHealth, formatAmount, getHistory, moveFunds, openAccount, pageSize,
  type Account, type Transaction,
} from "@/lib/accounts"

type DialogKind = "access" | "open" | "find" | "deposit" | "withdraw"
type History = { items: Transaction[]; page: number; hasMore: boolean }

const emptyHistory: History = { items: [], page: 0, hasMore: false }
const uuidPattern = /^[\da-f]{8}(?:-[\da-f]{4}){3}-[\da-f]{12}$/i
const dateFormat = new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" })

const dialogs = {
  access: {
    title: "API access",
    description: "Paste a bearer token issued for the account-service audience.",
    label: "Access token",
    placeholder: "Paste your access token",
    action: "Use token",
  },
  open: {
    title: "Open an account",
    description: "A new account starts with a balance of 0.00.",
    label: "Account number",
    placeholder: "e.g. KH-1001",
    action: "Open account",
  },
  find: {
    title: "Find an account",
    description: "Enter the account ID returned when the account was opened.",
    label: "Account ID",
    placeholder: "00000000-0000-0000-0000-000000000000",
    action: "Find account",
  },
  deposit: {
    title: "Deposit funds",
    description: "Enter the amount to add to this account.",
    label: "Amount",
    placeholder: "0.00",
    action: "Confirm deposit",
  },
  withdraw: {
    title: "Withdraw funds",
    description: "Enter the amount to withdraw from this account.",
    label: "Amount",
    placeholder: "0.00",
    action: "Confirm withdrawal",
  },
} satisfies Record<DialogKind, {
  title: string; description: string; label: string; placeholder: string; action: string
}>

const errorMessage = (error: unknown) => error instanceof Error ? error.message : "Something went wrong."

export default function App() {
  const [token, setToken] = useState("")
  const [health, setHealth] = useState<"checking" | "online" | "offline">("checking")
  const [account, setAccount] = useState<Account | null>(null)
  const [history, setHistory] = useState(emptyHistory)
  const [historyError, setHistoryError] = useState("")
  const [loadingHistory, setLoadingHistory] = useState(false)
  const [dialog, setDialog] = useState<DialogKind | null>(null)
  const [pendingDialog, setPendingDialog] = useState<DialogKind | null>(null)
  const [value, setValue] = useState("")
  const [dialogError, setDialogError] = useState("")
  const [submitting, setSubmitting] = useState(false)
  const [notice, setNotice] = useState("")

  useEffect(() => {
    const controller = new AbortController()
    const signal = AbortSignal.any([controller.signal, AbortSignal.timeout(5_000)])
    checkHealth(signal)
      .then((online) => { if (!controller.signal.aborted) setHealth(online ? "online" : "offline") })
      .catch(() => { if (!controller.signal.aborted) setHealth("offline") })
    return () => controller.abort()
  }, [])

  function showDialog(kind: DialogKind | null) {
    setDialog(kind)
    setDialogError("")
    setValue("")
  }

  function begin(kind: DialogKind) {
    if (kind !== "access" && !token) {
      setPendingDialog(kind)
      showDialog("access")
      return
    }
    setPendingDialog(null)
    showDialog(kind)
  }

  function clearAccount() {
    setAccount(null)
    setHistory(emptyHistory)
    setHistoryError("")
    setNotice("")
  }

  function loadPage(items: Transaction[], page: number) {
    setHistory({ items, page, hasMore: items.length === pageSize })
  }

  async function refreshHistory(page = 0) {
    if (!account || loadingHistory || submitting) return

    setLoadingHistory(true)
    setHistoryError("")
    try {
      const items = await getHistory(token, account.id, page)
      if (!items.length && page > history.page) {
        setHistory({ ...history, hasMore: false })
      } else {
        loadPage(items, page)
      }
      if (page === 0 && items[0]) {
        setAccount({ ...account, balance: items[0].balanceAfter })
      }
      setHealth("online")
    } catch (error) {
      setHistoryError(errorMessage(error))
    } finally {
      setLoadingHistory(false)
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!dialog || submitting) return

    const input = value.trim()
    if (!input) return
    setDialogError("")

    if (dialog === "access") {
      const nextToken = input.replace(/^Bearer\s+/i, "")
      if (!nextToken || /\s/.test(nextToken)) {
        setDialogError("Paste a single access token.")
        return
      }
      if (nextToken !== token) clearAccount()
      setToken(nextToken)
      showDialog(pendingDialog)
      setPendingDialog(null)
      return
    }

    setSubmitting(true)
    try {
      if (dialog === "open") {
        const opened = await openAccount(token, input)
        setAccount(opened)
        setHistory(emptyHistory)
        setHistoryError("")
        setNotice(`Account ${opened.accountNumber ?? opened.id} opened.`)
      } else if (dialog === "find") {
        if (!uuidPattern.test(input)) throw new Error("Enter a valid account ID in UUID format.")
        const items = await getHistory(token, input, 0)
        const sameAccount = account?.id.toLowerCase() === input.toLowerCase() ? account : undefined
        setAccount({ ...sameAccount, id: input, balance: items[0]?.balanceAfter ?? sameAccount?.balance })
        loadPage(items, 0)
        setHistoryError("")
        setNotice("Account found.")
      } else {
        if (!account) return
        const transaction = await moveFunds(token, account.id, dialog, input)
        setAccount({ ...account, balance: transaction.balanceAfter })
        setNotice(dialog === "deposit" ? "Deposit recorded." : "Withdrawal recorded.")
        setHistoryError("")
        showDialog(null)
        try {
          const items = await getHistory(token, account.id, 0)
          loadPage(items, 0)
          if (items[0]) setAccount({ ...account, balance: items[0].balanceAfter })
        } catch (error) {
          const known = history.page === 0
            ? [transaction, ...history.items.filter((item) => item.id !== transaction.id)]
            : [transaction]
          loadPage(known.slice(0, pageSize), 0)
          setHistoryError(`The transaction was recorded. ${errorMessage(error)}`)
        }
      }
      setHealth("online")
      showDialog(null)
    } catch (error) {
      setDialogError(errorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  async function copyAccountId() {
    if (!account) return
    try {
      await navigator.clipboard.writeText(account.id)
      setNotice("Account ID copied.")
    } catch {
      setNotice("Copy the account ID from the account card.")
    }
  }

  const busy = submitting || loadingHistory
  const movementDisabled = busy || !account || (!!account.status && account.status !== "ACTIVE")
  const dialogDetails = dialog ? dialogs[dialog] : null
  const accountTitle = account?.accountNumber ?? (account ? "Existing account" : "No account selected")

  return (
    <div className="workspace">
      <aside className="sidebar">
        <a className="brand" href="#overview">
          <span className="brand-mark"><Landmark aria-hidden="true" /></span>
          <span>Account <strong>Service</strong></span>
        </a>
        <nav className="navigation" aria-label="Workspace">
          <a className="nav-link" href="#overview"><LayoutGrid aria-hidden="true" /> Overview</a>
          <a className="nav-link" href="#transactions"><List aria-hidden="true" /> Transactions</a>
        </nav>
        <div className="sidebar-footer">
          <Button className="access-button" variant="ghost" onClick={() => begin("access")} disabled={busy}>
            <KeyRound aria-hidden="true" />
            <span>API access<small>{token ? "Token set" : "Token required"}</small></span>
          </Button>
        </div>
      </aside>

      <main className="main-content" id="overview">
        <header className="page-header">
          <div className="header-title">
            <div className="page-icon"><Wallet aria-hidden="true" /></div>
            <h1>Accounts</h1>
          </div>
          <div className="header-actions">
            <span className={`health health-${health}`} role="status">
              <span aria-hidden="true" />
              {health === "online" ? "API online" : health === "checking" ? "Checking API" : "API unreachable"}
            </span>
            <Button variant="outline" onClick={() => begin("find")} disabled={busy}>
              <Search aria-hidden="true" /> Find account
            </Button>
            <Button onClick={() => begin("open")} disabled={busy}>
              <Plus aria-hidden="true" /> Open account
            </Button>
          </div>
        </header>

        <div className="main-grid">
          <section className="account-panel" aria-labelledby="selected-account">
            <div className="account-top">
              <span className="account-label">Selected account</span>
              {account?.status && <Badge className="account-status" variant="secondary">{account.status.toLowerCase()}</Badge>}
            </div>
            <div className="account-info">
              <h2 id="selected-account">{accountTitle}</h2>
              {account ? (
                <div className="account-id">
                  <code>{account.id}</code>
                  <Button variant="ghost" size="icon-sm" onClick={copyAccountId} aria-label="Copy account ID">
                    <Clipboard aria-hidden="true" />
                  </Button>
                </div>
              ) : <p>Open an account or find one using its account ID.</p>}
            </div>
            <div className="balance">
              <span>Latest recorded balance</span>
              <strong>{account?.balance === undefined ? "—" : formatAmount(account.balance)}</strong>
            </div>
          </section>

          <Card className="movement-card">
            <CardHeader>
              <CardTitle>Move funds</CardTitle>
            </CardHeader>
            <CardContent className="movement-actions">
              <Button className="movement-button" variant="outline" onClick={() => begin("deposit")} disabled={movementDisabled}>
                <span className="movement-icon deposit"><ArrowDownLeft aria-hidden="true" /></span>
                <span>Deposit<small>Add funds to the selected account</small></span>
              </Button>
              <Button className="movement-button" variant="outline" onClick={() => begin("withdraw")} disabled={movementDisabled}>
                <span className="movement-icon withdrawal"><ArrowUpRight aria-hidden="true" /></span>
                <span>Withdraw<small>Take funds from the selected account</small></span>
              </Button>
            </CardContent>
          </Card>
        </div>

        <div className="notice" role="status">
          {notice && <><Check aria-hidden="true" /> {notice}</>}
        </div>

        <Card id="transactions" className="history-card">
          <CardHeader className="history-header">
            <CardTitle>Transaction history</CardTitle>
            <Button variant="outline" size="sm" onClick={() => refreshHistory()} disabled={!account || busy}>
              <RefreshCw className={loadingHistory ? "animate-spin" : undefined} aria-hidden="true" />
              Refresh
            </Button>
          </CardHeader>
          <CardContent>
            {historyError && (
              <Alert variant="destructive" className="history-error">
                <CircleAlert />
                <AlertDescription>{historyError}</AlertDescription>
              </Alert>
            )}
            <Table className="history-table" aria-label="Transaction history">
              <TableHeader>
                <TableRow>
                  <TableHead>Transaction</TableHead>
                  <TableHead>Date and time</TableHead>
                  <TableHead className="text-right">Amount</TableHead>
                  <TableHead className="text-right">Balance after</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {history.items.map((transaction) => {
                  const deposit = transaction.type === "DEPOSIT"
                  return (
                    <TableRow key={transaction.id}>
                      <TableCell>
                        <div className="transaction-type">
                          <span className={`movement-icon ${deposit ? "deposit" : "withdrawal"}`}>
                            {deposit ? <ArrowDownLeft aria-hidden="true" /> : <ArrowUpRight aria-hidden="true" />}
                          </span>
                          {deposit ? "Deposit" : "Withdrawal"}
                        </div>
                      </TableCell>
                      <TableCell><time dateTime={transaction.createdAt}>{dateFormat.format(new Date(transaction.createdAt))}</time></TableCell>
                      <TableCell className={`amount text-right ${deposit ? "amount-in" : ""}`}>
                        {deposit ? "+" : "−"}{formatAmount(transaction.amount)}
                      </TableCell>
                      <TableCell className="amount text-right">{formatAmount(transaction.balanceAfter)}</TableCell>
                    </TableRow>
                  )
                })}
                {history.items.length === 0 && (
                  <TableRow className="empty-row">
                    <TableCell colSpan={4}>
                      <div className="empty-state">
                        <span className="empty-icon"><List aria-hidden="true" /></span>
                        <strong>{account ? "No transactions yet" : "No account selected"}</strong>
                        <p>{account ? "Deposits and withdrawals will appear here." : "Select an account to view its transactions."}</p>
                      </div>
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
            {(history.items.length > 0 || history.page > 0) && (
              <div className="pagination">
                <span>Page {history.page + 1}</span>
                <div>
                  <Button size="sm" variant="outline" disabled={!history.page || busy} onClick={() => refreshHistory(history.page - 1)}>
                    Previous
                  </Button>
                  <Button size="sm" variant="outline" disabled={!history.hasMore || busy} onClick={() => refreshHistory(history.page + 1)}>
                    Next
                  </Button>
                </div>
              </div>
            )}
          </CardContent>
        </Card>
      </main>

      <Dialog open={dialog !== null} onOpenChange={(open) => { if (!open && !submitting) showDialog(null) }}>
        <DialogContent showCloseButton={!submitting}>
          {dialogDetails && (
            <form onSubmit={submit} className="dialog-form" key={dialog}>
              <DialogHeader>
                <DialogTitle>{dialogDetails.title}</DialogTitle>
                <DialogDescription>{dialogDetails.description}</DialogDescription>
              </DialogHeader>
              <div className="dialog-field">
                <Label htmlFor="operation-input">{dialogDetails.label}</Label>
                <Input
                  id="operation-input"
                  type={dialog === "access" ? "password" : "text"}
                  inputMode={dialog === "deposit" || dialog === "withdraw" ? "decimal" : undefined}
                  autoComplete="off"
                  spellCheck={false}
                  autoFocus
                  required
                  maxLength={dialog === "open" ? 20 : dialog === "find" ? 36 : undefined}
                  placeholder={dialogDetails.placeholder}
                  value={value}
                  disabled={submitting}
                  aria-invalid={!!dialogError}
                  onChange={(event) => setValue(event.target.value)}
                />
                {dialog === "access" && <p className="field-hint">The token stays in this tab until you refresh or clear it.</p>}
                {(dialog === "deposit" || dialog === "withdraw") && account && (
                  <p className="field-hint">Account {account.accountNumber ?? account.id}</p>
                )}
              </div>
              {dialogError && (
                <Alert variant="destructive">
                  <CircleAlert />
                  <AlertDescription role="alert">{dialogError}</AlertDescription>
                </Alert>
              )}
              <DialogFooter>
                {dialog === "access" && token ? (
                  <Button type="button" variant="outline" onClick={() => {
                    setToken("")
                    clearAccount()
                    showDialog(null)
                  }}>Clear token</Button>
                ) : <Button type="button" variant="outline" onClick={() => showDialog(null)} disabled={submitting}>Cancel</Button>}
                <Button type="submit" disabled={submitting || !value.trim()}>
                  {submitting && <LoaderCircle className="animate-spin" aria-hidden="true" />}
                  {dialogDetails.action}
                </Button>
              </DialogFooter>
            </form>
          )}
        </DialogContent>
      </Dialog>
    </div>
  )
}
