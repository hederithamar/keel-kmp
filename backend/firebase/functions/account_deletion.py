"""
Deleting another person's account at the request of whoever operates the app, dependency-free (tested by
`test_account_deletion.py`). `main.py` uses it from `account_deletion_requested` (when `accountDeletions/{uid}` is
created; the permission is `account.delete`, admin only).

It deletes the same as when the person deletes their own account from Profile (`FirestoreAccess.deleteAccount` in the
app): their profile with everything inside it, their "Love" (subtracting the count), their roles and what they
requested, what they reported and their access; then their sign-in account. What they published stays, as when they
delete it themselves. A project that keeps more of a person's data elsewhere deletes it from its own trigger on
`users/{uid}` being deleted (like `purchases_account_deleted`).
"""

REASONS = ("requested", "spam", "conduct", "other")

# Where else a person leaves documents with their uid: (collection, field, whether it is a collection group query).
TRACES = (
    ("roles", "uid", True),
    ("roleRequests", "uid", True),
    ("reports", "reporterUid", False),
)


def problem(uid, request, requester_is_admin, target_is_admin):
    """
    Why the request [request] to delete [uid] is not carried out (None if it is). The rules already check it; it is
    checked again here because the server deletes without going through them.
    """
    if not request or request.get("state") != "pending":
        return "not pending"
    if request.get("uid") != uid:
        return "not for this account"
    if not requester_is_admin:
        return "not requested by an admin"
    if target_is_admin:
        return "the account is an admin's"
    if request.get("by") == uid:
        return "the account is the requester's own"
    return None
