_*This project is not in active development or support*_

# Trip-O-Meter
[![Release](https://img.shields.io/github/release/midhunhk/trip-o-meter.svg)](https://github.com/midhunhk/trip-o-meter/releases) 
[![GitHub commits](https://img.shields.io/github/commits-since/midhunhk/trip-o-meter/v3.1.3.svg)](https://github.com/midhunhk/trip-o-meter) 
[![Issues](https://img.shields.io/github/issues/midhunhk/trip-o-meter.svg)](https://github.com/midhunhk/trip-o-meter/issues)  

<img alt="Trip O Meter" src="/resources/promotional/feature_graphic_v2.png" width="820"/>

"Trip 'O Meter" is an Android app to help you with planning and expenses on a trip.

## Screenshots
<img alt="Trip O Meter" src="/resources/promotional/fuel_costs.jpg" width="200"/> <img alt="Trip O Meter" src="/resources/promotional/expense_add.jpg" width="200"/> <img alt="Trip O Meter" src="/resources/promotional/expense_share.jpg" width="200"/> <img alt="Trip O Meter" src="/resources/promotional/expense_items.jpg" width="200"/>

## Motivation
The idea for Trip O Meter was born out of my past experiences with trips. An ease to calculate fuel required for road trips and to manage expenses when going with friends.

## Features
- Fuel Quantity and Price Calculation
- Trip Expense Calculations - (Under Development)
- Current Fuel prices in India - (Under Development)
- Open Source

## Development Branch Name
The codenames for development branches are names of Lost or Mythical cities from world history. They are named in alphabetical order and correspond to features of a public release. 

The current development branch name is :

***Feather Mountain*** (羽山, Yǔshān) is a mountain in Chinese mythology tied to the story of the Great Flood.
Gun, who tried and failed to hold back the flood waters, is said to have been exiled there by Emperor Shun,
or in other tellings executed on its outskirts.

Feather Mountain is the development branch for version 4.0, a modernization of the app
(Kotlin, Room, Material 3). See the plan in [guides/RELEASE-PLAN-v4.md](guides/RELEASE-PLAN-v4.md).

The previous branch, ***El Dorado***, shipped as versions 3.1.0 and 3.1.3 and is fully merged into `master`.

See more - [Codenames](https://github.com/midhunhk/trip-o-meter/wiki/Codenames)

## Installation
Clone this repo and import the project as an existing Android project in Android Studio. This is a gradle based Android project that supports API 26 (Oreo) and up. Building needs JDK 21 (Android Studio's bundled JDK works).

### Source Code
Clone this repo and checkout the latest development branch for bleeding edge features.

```
git clone https://github.com/midhunhk/trip-o-meter.git

Open the project in Android Studio
```

### Play Store
Get the latest release version of the app from the Google Play Store.

<a href="https://play.google.com/store/apps/details?id=com.ae.apps.tripmeter">
 <img alt="Get it on Google Play" width="200px" src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png">
</a>

## Contribute
You can contribute to this project by sharing ideas or features you would like to see or code, reviews to the project codebase. Follow below links.

- [Ideas and Enhancements](https://github.com/midhunhk/trip-o-meter/projects/1)  
- [Found a bug? Raise an Issue](https://github.com/midhunhk/trip-o-meter/issues)  
- [Project wiki](https://github.com/midhunhk/trip-o-meter/wiki)

## Components
* [Ae Apps Lib](https://github.com/midhunhk/ae-apps-library)
* [Trip O Meter Web](https://github.com/RaghuChandrasekaran/trip-o-meter-web)

@[RaghuChandrasekaran](https://github.com/RaghuChandrasekaran) contributes the API for current fuel prices in India.

## App Page
The App Page is hosted at [https://midhunhk.github.io/trip-o-meter/](https://midhunhk.github.io/trip-o-meter/)

## License
This project is released under MIT license

MIT License

Copyright (c) 2023 Midhun Harikumar

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
