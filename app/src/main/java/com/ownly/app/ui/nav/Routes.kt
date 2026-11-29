package com.ownly.app.ui.nav

/** All navigation route patterns in one place. */
object Routes {
    const val HOME = "home"
    const val CASES = "cases"
    const val SETTINGS = "settings"
    const val ADD_PRODUCT = "addProduct"
    const val EDIT_PRODUCT = "edit/{productId}"
    const val PRODUCT_DETAIL = "product/{productId}"
    const val CASE_DETAIL = "case/{caseId}"
    const val HELP = "help"
    const val VIEWER = "viewer?title={title}&files={files}"

    fun productDetail(productId: String) = "product/$productId"
    fun caseDetail(caseId: String) = "case/$caseId"
    fun editProduct(productId: String) = "edit/$productId"

    /** [files] are attachment page ids; joined with "|" so a URL keeps working. */
    fun viewer(title: String, files: List<String>) =
        "viewer?title=${android.net.Uri.encode(title)}&files=${android.net.Uri.encode(files.joinToString("|"))}"
}
