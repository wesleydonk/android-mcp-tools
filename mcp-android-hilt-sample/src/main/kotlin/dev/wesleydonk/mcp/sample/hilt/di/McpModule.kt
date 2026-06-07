package dev.wesleydonk.mcp.sample.hilt.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dev.wesleydonk.mcp.android.AndroidMcpTool
import dev.wesleydonk.mcp.sample.hilt.tools.AppInfoTool
import dev.wesleydonk.mcp.sample.hilt.tools.CatFactTool
import dev.wesleydonk.mcp.sample.hilt.tools.PackageNameTool

@Module
@InstallIn(SingletonComponent::class)
abstract class McpModule {

    @Binds
    @IntoSet
    abstract fun bindAppInfo(impl: AppInfoTool): AndroidMcpTool

    @Binds
    @IntoSet
    abstract fun bindCatFact(impl: CatFactTool): AndroidMcpTool

    @Binds
    @IntoSet
    abstract fun bindPackageName(impl: PackageNameTool): AndroidMcpTool
}
