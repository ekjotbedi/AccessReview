# Guide: fixing each problem

For the person who makes the change in Active Directory. After any fix, the finding closes on the next import.

| Message | What to check | How to fix it |
|---|---|---|
| Account is disabled but still belongs to a group | Is the person away for a while, or gone? | Remove every group. If they return, access is granted again for their role |
| Belongs to a group this role does not need | Did they change jobs, or cover for someone? | Remove the group. If they truly need it, keep it and say why |
| Service account password is over 90 days old | Which jobs use it? Ask the owner first | Change the password, update each job, then check that the next run works |
| Service account has no owner | Who asked for it? Which system uses it? | Record an owner. If nobody needs it, disable it |
| Nobody has signed in for over 90 days | Is the person on leave? | Disable the account. Enable it again when they return |

## When to escalate

Tell the security team straight away if a disabled account has signed in, or if nobody can explain a group that approves payments or administers production.
