"""Program consistency agent: plain code, no AI.

Checks the numbers the BRD states against each other and against the business rules in the use case
specifications (BR-01.02-xx product program, BR-01.03-xx co-lending, BR-01.04-xx DLG and limits).
Central values come from context/regulatory.yaml.
"""
import yaml


def _n(v):
    try:
        return float(str(v).replace(",", ""))
    except (TypeError, ValueError):
        return None


def _r(v):
    """Rupee amount in crore or lakh, as Indian readers expect."""
    if v >= 1e7:
        return f"₹{v / 1e7:g} crore"
    if v >= 1e5:
        return f"₹{v / 1e5:g} lakh"
    return f"₹{v:,.0f}"


def run(profile: dict) -> list:
    reg = yaml.safe_load(open("context/regulatory.yaml"))
    p = profile.get("program") or {}
    d = profile.get("dlg") or {}
    lim = profile.get("limits") or {}
    co = profile.get("co_lending") or {}
    out = []

    def add(check, sev, owner, finding, how, question, br):
        out.append({"check": check, "severity": sev, "owner": owner, "finding": finding,
                    "how_identified": how, "question": question, "rule": br})

    # BR-01.02-01 pricing grid inside the rate band
    lo, hi = _n(p.get("rate_min")), _n(p.get("rate_max"))
    for g in p.get("pricing_grid") or []:
        r = _n(g.get("rate"))
        if r is not None and lo is not None and hi is not None and not (lo <= r <= hi):
            add("CON-01", "high", "business", f"Pricing grid rate {r:g}% for band '{g.get('band')}' is outside the rate band {lo:g}-{hi:g}%",
                f"Compared each pricing-grid rate with the stated rate band; {r:g}% is outside {lo:g}-{hi:g}%.",
                f"Which is right for band '{g.get('band')}': the grid rate or the band?", "BR-01.02-01")
    # BR-01.02-02 every fee on the KFS
    kfs = {k.strip().lower() for k in p.get("kfs_charges") or []}
    if kfs:
        for f in p.get("fees") or []:
            name = (f.get("name") or "").strip()
            if name and not any(name.lower() in k or k in name.lower() for k in kfs):
                add("CON-02", "high", "compliance", f"Charge '{name}' is in the fee table but not on the KFS",
                    "Compared the fee table with the list of charges the BRD says appear on the KFS; this charge has no KFS line.",
                    f"Should '{name}' be added to the KFS, or removed? A charge not on the KFS cannot be collected.", "BR-01.02-02")
            if f.get("gst") is None and name:
                add("CON-02", "low", "business", f"GST treatment not stated for '{name}'",
                    "The fee table gives no GST flag for this charge.", f"Is GST charged on '{name}'?", "UC-01.02 data elements")
    # BR-01.02-03 cooling-off minimum
    days = _n(p.get("cooling_off_days"))
    short = any((_n(t) or 99) < 7 for t in p.get("tenure_days") or [])
    minimum = reg["cooling_off_min_days_short"] if short else reg["cooling_off_min_days"]
    if days is not None and days < minimum:
        add("CON-03", "high", "compliance", f"Cooling-off period {days:g} day(s) is below the minimum of {minimum} day(s)",
            f"Compared the stated cooling-off days with the central minimum in context/regulatory.yaml ({minimum}).",
            f"Can the cooling-off period be raised to at least {minimum} days?", "BR-01.02-03")
    # BR-01.02-04 merchant payout and subvention only for purchase finance
    if p.get("purchase_finance") is False:
        if p.get("disbursement_to") == "merchant":
            add("CON-04", "high", "business", "Disbursement to a merchant on a product that is not purchase finance",
                "The product is not purchase finance, but the BRD sends the money to a merchant.",
                "Is this a purchase-finance product, or should disbursement go to the borrower?", "BR-01.02-04")
        if p.get("subvention"):
            add("CON-04", "high", "business", "Subvention (no-cost EMI) on a product that is not purchase finance",
                "Subvention is allowed only for purchase-finance products.", "Should subvention be removed for this product?", "UC-01.02 data elements")
    # Amount range consistency
    amin, amax = _n(p.get("amount_min")), _n(p.get("amount_max"))
    if amin is not None and amax is not None and amin > amax:
        add("CON-05", "high", "business", f"Minimum amount {_r(amin)} is above maximum {_r(amax)}", "Compared the amount range.", "Which amount range is right?", "UC-01.02")
    pb = _n(lim.get("per_borrower"))
    if pb is not None and amax is not None and pb > amax:
        add("CON-05", "medium", "risk", f"Per-borrower maximum {_r(pb)} is above the program maximum {_r(amax)}",
            "Compared the per-borrower limit with the program's maximum loan amount.", "Which maximum applies?", "UC-01.04 data elements")
    # BR-01.04-01 / 02 DLG cap and form
    pct = _n(d.get("percent"))
    if pct is not None and pct > reg["dlg_cap_percent"]:
        add("CON-06", "high", "compliance", f"DLG of {pct:g}% is above the cap of {reg['dlg_cap_percent']}%",
            f"Compared the DLG % with the central cap in context/regulatory.yaml ({reg['dlg_cap_percent']}%).",
            "Can the DLG be brought within the cap, or the covered portfolio redefined?", "BR-01.04-01")
    form = (d.get("form") or "").lower()
    if form and not any(a in form for a in reg["allowed_dlg_forms"]):
        add("CON-06", "high", "compliance", f"DLG form '{d.get('form')}' is not an allowed form",
            f"Allowed forms are {', '.join(reg['allowed_dlg_forms'])}.", "Which allowed form will be used?", "BR-01.04-02")
    # Limits order and temporary increases
    dly, mth, tot = _n(lim.get("daily")), _n(lim.get("monthly")), _n(lim.get("overall"))
    if dly is not None and mth is not None and dly > mth:
        add("CON-07", "high", "risk", f"Daily cap {_r(dly)} is above the monthly cap {_r(mth)}", "Checked daily ≤ monthly ≤ overall.", "Which cap is right?", "UC-01.04 data elements")
    if mth is not None and tot is not None and mth > tot:
        add("CON-07", "medium", "risk", f"Monthly cap {_r(mth)} is above the overall limit {_r(tot)}", "Checked daily ≤ monthly ≤ overall.", "Which limit is right?", "UC-01.04 data elements")
    for t in lim.get("temporary_increases") or []:
        if not t.get("end"):
            add("CON-08", "high", "risk", "Temporary limit increase has no end date",
                "A temporary increase is stated without an end date.", "When does the temporary increase end?", "BR-01.04-05")
    # BR-01.03-01 co-lending shares
    shares = {k: _n(v) for k, v in (co.get("shares") or {}).items() if _n(v) is not None}
    if shares:
        total = sum(shares.values())
        if abs(total - 100) > 0.01:
            add("CON-09", "high", "business", f"Co-lending shares add up to {total:g}%, not 100%", "Added the lenders' shares.", "What are the correct shares?", "UC-01.03 data elements")
        for lender, s in shares.items():
            if s < reg["min_retention_percent"]:
                add("CON-09", "high", "compliance", f"{lender}'s share of {s:g}% is below the minimum retention of {reg['min_retention_percent']}%",
                    f"Compared each lender's share with the central minimum retention ({reg['min_retention_percent']}%).",
                    "Can the split be changed so each lender retains at least the minimum?", "BR-01.03-01")
        if co.get("blended_rate_in_kfs") is False:
            add("CON-10", "high", "compliance", "Blended rate and each lender's role are not disclosed in the KFS",
                "The co-lending section does not put the blended rate and lender roles on the KFS.", "Will the KFS show the blended rate and both lenders?", "BR-01.03-05")
    return out
