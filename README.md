# Компьютерная графика · Задание 2

Демонстрация растеризации треугольников и отрезков на Java 25. Алгоритмы сами выбирают пиксели и вычисляют цвет каждого из них. Swing показывает готовые изображения.

## Запуск

В IntelliJ IDEA откройте корень проекта, выберите JDK 25 и запустите [Main.main](src/Main.java). Все зависимости входят в JDK.

- **Треугольники, вариант 8★.** Переключатели над рисунком выбирают способ заливки. Вершины и цвета у обеих реализаций одинаковые, поэтому изображения должны совпасть. Прямоугольник справа вверху составлен из двух треугольников с общей диагональю.
- **Отрезки, вариант 2.** Алгоритм Брезенхэма рисует цветной контур. Белая точка в центре показывает отрезок с совпадающими концами.

## Как заменить алгоритм

[DemoImages.triangles](src/cg/demo/DemoImages.java) принимает объект интерфейса [TriangleRasterizer](src/cg/raster/TriangleRasterizer.java). Для каждой фигуры сцена вызывает `rasterizer.render(surface, a, b, c)`. Java выбирает метод по фактическому типу объекта. В окне выбор делает обработчик кнопки. В собственном коде можно передать нужную реализацию напрямую.

```java
import cg.demo.DemoImages;
import cg.raster.BoundingBoxTriangleRasterizer;
import cg.raster.ScanlineTriangleRasterizer;
import cg.raster.TriangleRasterizer;
import java.awt.image.BufferedImage;

class Example {
    public static void main(String[] args) {
        TriangleRasterizer rasterizer = new ScanlineTriangleRasterizer();
        BufferedImage first = DemoImages.triangles(rasterizer);

        rasterizer = new BoundingBoxTriangleRasterizer();
        BufferedImage second = DemoImages.triangles(rasterizer);
    }
}
```

| Реализация | Как выбираются пиксели |
|---|---|
| [ScanlineTriangleRasterizer](src/cg/raster/ScanlineTriangleRasterizer.java) | Для каждой строки находит пересечения с рёбрами. Левую границу округляет вверх, правую вниз. Например, между 2,3 и 7,8 лежат целые координаты от 3 до 7 включительно. |
| [BoundingBoxTriangleRasterizer](src/cg/raster/BoundingBoxTriangleRasterizer.java) | Обходит ограничивающий прямоугольник. Пиксель внутри, если он лежит с одной стороны от всех трёх направленных рёбер. Точки на границе тоже закрашиваются. |

Обе реализации используют [Triangle](src/cg/raster/Triangle.java) для вычисления цвета. Вес вершины A в точке P равен площади PBC, делённой на площадь ABC. Аналогично вычисляются веса B и C. В центре тяжести веса равны 1/3, поэтому красная, зелёная и синяя вершины дают серый цвет `RGB(85, 85, 85)`.

## Где хранятся пиксели

[PixelSurface](src/cg/raster/PixelSurface.java) задаёт размеры поверхности и операцию `setArgb`. В демонстрации [ImageSurface](src/cg/raster/ImageSurface.java) записывает цвет в `BufferedImage`. В тестах обе задачи работают также с массивом `int[][]`. Чтобы подключить новый способ вывода, достаточно реализовать три метода поверхности.

- [Vertex](src/cg/raster/Vertex.java) хранит целочисленные координаты центра пикселя и цвет `0xAARRGGBB`. Начало координат слева сверху, ось Y направлена вниз.
- [Argb](src/cg/raster/Argb.java) интерполирует каналы отдельно, включая прозрачность. Округление выполняется после суммирования вкладов. Для очень больших треугольников используется `BigInteger`, чтобы избежать переполнения.
- [LineRasterizer](src/cg/raster/LineRasterizer.java) пропускает невидимые шаги вдоль ведущей оси. Положение градиента вычисляется по полной длине отрезка.
- Треугольник нулевой площади пропускается. Для отрезка нулевой длины берётся цвет первой вершины. На общем ребре действует последняя запись пикселя.

## Сборка и тесты

В PowerShell из корня проекта с JDK 25 в `PATH` выполните команды ниже. Для запуска приложения после сборки используйте `java -cp out/classes Main`.

```powershell
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
$tests = (Get-ChildItem test -Recurse -Filter *.java).FullName
javac -encoding UTF-8 -Xlint:all -Werror -d out/classes $sources
javac -encoding UTF-8 -Xlint:all -Werror -cp out/classes -d out/tests $tests
java -cp 'out/classes;out/tests' RasterizationTest
java -cp 'out/classes;out/tests' cg.raster.LineRasterizerTest
java -cp 'out/classes;out/tests' DemoTest
```

| Проверка | Что проверяет |
|---|---|
| [RasterizationTest](test/RasterizationTest.java) | Цвета и маски покрытия, все шесть перестановок вершин, общие рёбра, отсечение и крайние координаты. Дополнительно сравнивает два алгоритма на 500 треугольниках. |
| [LineRasterizerTest](test/cg/raster/LineRasterizerTest.java) | Сравнивает 1 995 пар точек в обоих направлениях с полным проходом Брезенхэма. |
| [DemoTest](test/DemoTest.java) | Сопоставляет пиксели двух кадров, переключает кнопки и считает вызовы каждого растеризатора. Проверяет и исходные методы класса `Rasterization`. |

Для подключения алгоритмов к другому проекту после сборки выполните `jar --create --file out/cg-raster.jar -C out/classes cg/raster`. Этот архив содержит только пакет растеризации.
