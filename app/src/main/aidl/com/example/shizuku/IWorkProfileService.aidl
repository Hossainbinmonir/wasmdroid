package com.example.shizuku;

interface IWorkProfileService {
    void destroy();
    int getServiceUid();
    String getUsersJson();
    String createWorkProfile(String name, String hostPackage);
    String setAsProfileOwner(int userId, String hostPackage);
    String startUser(int userId);
    String stopUser(int userId);
    String removeUser(int userId);
    String listPackagesForUser(int userId, boolean thirdPartyOnly);
    String listDisabledOrSuspendedForUser(int userId);
    String listAllImes();
    String listEnabledImesForUser(int userId);
    String cloneAndPreparePackage(String packageName, int userId);
    String setPackageSuspended(String packageName, int userId, boolean suspend);
    String uninstallPackageForUser(String packageName, int userId);
    String launchPackageInUser(String packageName, int userId);
    String enableAndSelectIme(String imeId, int userId, boolean setAsDefault);
    String repairWorkEnvironment(int userId);
}
