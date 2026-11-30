package com.mowtiie.writa.feature.settings.backup

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class BackupModule {
    @Binds
    abstract fun bindDocumentOpener(documents: ContentResolverDocuments): DocumentOpener

    companion object {
        @Provides
        fun provideBackupCodec(): BackupCodec = BackupFormat()
    }
}
