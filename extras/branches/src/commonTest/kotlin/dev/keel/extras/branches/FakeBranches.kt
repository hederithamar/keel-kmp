package dev.keel.extras.branches

/** A directory that answers what the test says; null = it could not be read. */
internal class FakeBranches(var directory: Directory?) : Branches {
    override suspend fun load(): Directory? = directory
    override fun known(): Directory? = directory
}
