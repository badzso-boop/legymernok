<!-- Forrás: https://h5p.org/documentation/for-developers/best-practices · letöltve: 2026-12-01 -->

# Best practice

## You are here

H5P Guides 

# Best practice

H5P is a very open standard. This is positive for flexibility. Most content may be produced as H5P. But this also allows for bad code, security weaknesses and code that may be difficult to reuse. Therefore, the best practices listed below should be followed to get the most from H5P.

## Reusability

Think reusability when creating a library. H5P support dependencies between libraries, so the same small quiz-library may be used in various larger packages or libraries.

## Library updates

H5P support library updates. This enables all content using a common library to be updated at once. This must be accounted for when writing new libraries. A library should be as general as possible. The content format should be well planned so there are no changes to the required content data when a library is updated. Note: It is possible to change the content structure in new minor or major versions of a library.Multiple versions of a library may exist at the same time, only patch level updates will be automatically installed.

## Independence

An H5P should not interact directly with the containing website. It shall only affect elements within its own generated DOM tree. Elements shall also only be injected within the target defined on initialization. This is to avoid dependencies to a specific platform or web page.

## Namespace conflicts

Prefix objects, global functions, etc with h5p to minimize the chance of namespace conflicts with the rest of the web page. Remember that there may also be multiple H5P objects inserted on a page, so plan ahead to avoid conflicts.

## jQuery

H5P supplies its own copy of jQuery as *H5P.jQuery*. Use this rather than assuming *$* is defined.

## Responsiveness

Content should be responsive and adapt to various screen sizes.

## Universal design

Content should be [WCAG 2.1](https://www.w3.org/WAI/WCAG21/quickref/?versions=2.0) AA compliant.

## Valid code

- All generated HTML should validate.
- All CSS should validate (some browser specific non-standard CSS may at times be required)
- Best practices for javascript, html, etc. should of course also be followed when writing an H5P.
- Follow the H5P coding style by verifying your code using eslint, and the config found [here](https://github.com/h5p/h5p-dev-tools/blob/master/.eslintrc.json)

[Check your markup here.](http://validator.w3.org/)

- [Coding guidelines](/documentation/for-developers/coding-guidelines)
- [Responsive design](/documentation/for-developers/responsive-design)
- [How to separate your code into libraries](/documentation/for-developers/best-practices/separating-code-into-libraries)

