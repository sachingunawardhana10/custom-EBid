# Customs eBid – Proposed Contracts

## Automatic Bidding Priority Rule

**Status:** Proposed – Pending Team Confirmation

When multiple active AutoBid configurations compete in the same auction, the Bidding Service uses the following priority order:

1. **Maximum Amount – Descending:** The AutoBid with the highest `maximumAmount` receives priority.
2. **Creation Time – Ascending:** If maximum amounts are equal, the AutoBid registered earlier (`createdAt`) receives priority.
3. **ID – Ascending:** If both maximum amounts and creation timestamps are equal, the AutoBid with the smaller UUID (`id`) receives priority as a deterministic fallback.

### Ordering Summary

```text
maximumAmount DESC
createdAt ASC
id ASC
```

The UUID tie-breaker ensures deterministic ordering when the first two fields are equal. It is a fallback rule and does not replace the earlier-registration priority rule.

This rule is implemented in the Bidding Service automatic bidding engine. Team confirmation is still pending.
