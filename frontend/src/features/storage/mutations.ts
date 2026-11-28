import {useMutation} from "@tanstack/react-query";
import queryClient from "@/app/queryClient.ts";
import {storageApi} from "@/features/storage/api.ts";
import {storageQueryKey} from "@/features/storage/queries.ts";
import {notifyError} from "@/lib/notify.ts";

const invalidateStorage = () => void queryClient.invalidateQueries({queryKey: storageQueryKey});

export const useSetQuota = () =>
    useMutation({
        mutationFn: storageApi.setQuota,
        onSuccess: invalidateStorage,
        onError: error => notifyError(error),
    });

export const usePreviewCleanup = () =>
    useMutation({
        mutationFn: storageApi.previewCleanup,
        onError: error => notifyError(error),
    });

export const useRunCleanup = () =>
    useMutation({
        mutationFn: storageApi.runCleanup,
        onSuccess: invalidateStorage,
        onError: error => notifyError(error),
    });

export const useDisableAutoBackup = () =>
    useMutation({
        mutationFn: storageApi.disableAutoBackup,
        onSuccess: invalidateStorage,
        onError: error => notifyError(error),
    });
