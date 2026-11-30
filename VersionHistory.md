## Trip 'O Meter Version History
## Version 4.0 (Feather Mountain)
**Trip O Meter 4.0.0 [Unreleased]**
* In development; see [guides/RELEASE-PLAN-v4.md](guides/RELEASE-PLAN-v4.md)
* [FIXED] Deleting a trip left its expenses behind and could delete an expense from another trip
* [FIXED] The person who paid an expense was not credited unless they were also one of its members
* [FIXED] App crash when entering "." as a distance, price, mileage or expense amount
* [FIXED] Balances of expenses saved by earlier versions, where the payer was not a member
* [FIXED] Crashes and lost input after rotating the screen or when Android closed the app in the background
* [FIXED] "View source" on the About screen did not open the project page
* [IMPROVED] Contacts and trips are read in the background, so screens no longer freeze
* [IMPROVED] Amounts are exact to the cent; uneven splits add up to the total
* [IMPROVED] Rewritten in Kotlin
* [REMOVED] The unused Settings screen
* [ADDED] Trip members can be typed in; they no longer have to be phone contacts
* [IMPROVED] The app no longer asks for access to your contacts; picking a contact shares only that contact
* [CHANGED] Members of trips from earlier versions are named Member 1, Member 2… after the upgrade
* [CHANGED] Members are shown with their initials instead of contact photos
* [IMPROVED] New database; existing trips and expenses are moved over on first launch

## Version 3.1 (El Dorado)
**Trip O Meter 3.1.3 [Jul 2025]**
* [IMPROVED] Target API 36
* [IMPROVED] Use lib-aeapps v5.0.0-beta.03
* [ADDED] Unit tests for fuel calculation and contacts
* [IMPROVED] Removed obsolete code

**Trip O Meter 3.1.0 [Jun 2024]**
* [IMPROVED] Target API 34
* [IMPROVED] Use lib-aeapps v5.0.0-alpha.20
* [IMPROVED] Updated AndroidX and Material libraries

## Version 3.0 (Dvaraka)
**Trip O Meter 3.0.0 [Aug 2023]**
* [IMPROVED] Hero image
* [IMPROVED] Target API 33
* [IMPROVED] Use lib-aeapps v5

## Version 2.1 (Camelot)
**Trip O Meter 2.1.3 [Jul 2017]**
* [FIXED] FAB Layout issues
* [ADDED] Unit Testing
* [IMPROVED] Layouts and performance

## Version 2.0 (Balanjar)
**Trip O Meter 2.0.19 [Apr 2017]**
* [FIXED] App crash on selecting contacts without phone numbers

**Trip O Meter 2.0.18 [Mar 2017]**
* [ADDED] Permissions for accessing contacts, Marshmallow and up
* [FIXED] App crash on go back to TripsListFragment

**Trip O Meter 2.0.16 [Feb 2017]**
* [ADDED] Calculate Trip Expense Share
* [ADDED] Display Trip Expense Share
* [ADDED] Display Trip Expense details
* [ADDED] Show total trip expense amount
* [REMOVED] Default profile feature
* [ADDED] Update lists on adding an expense

**Trip O Meter 2.0.12 [Feb 2017]**
* [ADDED] Default Profile Picker
* [ADDED] Material style DialogFragments

**Trip O Meter 2.0.10 [Feb 2017]**
* [ADDED] More Database interactions

**Trip O Meter 2.0.8 [Feb 2017]**
* [ADDED] Add Trips List Fragment
* [ADDED] Add AddTripDialog Fragment
* [ADDED] Add AddTripExpenseDialog Fragment

**Trip O Meter 2.0.0 [Jan 2017]**
* [ADDED] Add Trip Expenses Fragment
* [ADDED] Create TripExpensesDatabase and related methods
* [ADDED] Remember and restore last used feature
* [FIXED] NullPointer on orientation changes in trip details

## Version 1.0 (Atlantis)
**Trip O Meter 1.0.0 [Jan 2017]**
* [RELEASE] First Public Release

**Trip O Meter 0.1.4 [Jan 2017]**
* [ADDED] Add Settings Activity

**Trip O Meter 0.1.3 [Jan 2017]**
* [ADDED] Add Fuel Price Fragment and Bottom Navigation Sheet
* [RELEASE] First Public Beta Release in PlayStore

**Trip O Meter 0.1.2 [Dec 2016]**
* Initial running version
* Implemented Core Fuel estimate calculation
