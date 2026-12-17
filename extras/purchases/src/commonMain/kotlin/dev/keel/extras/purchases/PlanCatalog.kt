package dev.keel.extras.purchases

/** A plan with the ids of its product in the stores: any of them gives the same plan (monthly and annual). */
data class CatalogPlan(val plan: Plan, val products: List<String>)

/**
 * What the app sells and what each thing is called in the stores. The project's is [KeelPlans], generated from
 * `config/plans.toml`; the server reads the same file, so app and server translate the same way.
 */
class PlanCatalog(val entries: List<CatalogPlan>) {
    val plans: List<Plan> = entries.map { it.plan }

    fun plan(id: String): Plan? = entries.firstOrNull { it.plan.id == id }?.plan

    /** The store products that give [plan]; empty if the plan is not in this catalog. */
    fun productsOf(plan: Plan): List<String> = entries.firstOrNull { it.plan.id == plan.id }?.products.orEmpty()

    /**
     * The plan that store product [product] gives. Google Play names a subscription as "id:base-plan": only the
     * id is compared.
     */
    fun planOf(product: String): Plan? {
        val id = product.substringBefore(':')
        return entries.firstOrNull { id in it.products }?.plan
    }
}
